package src.web;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import src.DatabaseConnection;
import src.authentication.Auth;
import src.model.*;
import org.mindrot.jbcrypt.BCrypt;
import src.services.AccountStorage;
import src.services.MembershipFeeCalculator;
import src.services.PaymentStorage;
import src.services.StudentRosterStorage;

/** Web layer: serves public/index.html and a JSON API that reuses the existing OrgMate classes. */
public class ApiServer {

    // token -> user JSON (kept in memory, like the rest of the app)
    private static final Map<String, Map<String, String>> sessions = new HashMap<>();
    private static final String ROW = "\u00B6", COL = "\u00A6";

    public static void main(String[] args) throws Exception {
        Class.forName("org.postgresql.Driver"); // needed when started with mvn exec:java
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", ex -> {
            Path page = Paths.get("public", "index.html");
            if (!ex.getRequestURI().getPath().equals("/") || !Files.exists(page)) { send(ex, 404, "{\"error\":\"Not found\"}"); return; }
            byte[] b = Files.readAllBytes(page);
            ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            ex.sendResponseHeaders(200, b.length);
            ex.getResponseBody().write(b);
            ex.close();
        });

        server.createContext("/api/officer-code", ex -> handle(ex, b -> {
            return Auth.authorizeOfficer(b.getOrDefault("code", "").trim())
                ? ok(null) : err("Invalid administration code.");
        }));
        server.createContext("/api/signup", ex -> handle(ex, ApiServer::signup));
        server.createContext("/api/login", ex -> handle(ex, ApiServer::login));
        server.createContext("/api/me", ex -> {
            Map<String, String> u = sessions.get(token(ex));
            send(ex, u == null ? 401 : 200, u == null ? "{\"error\":\"Not logged in.\"}" : ok(u));
        });
        server.createContext("/api/student/tickets", ex -> handleAuth(ex, ApiServer::studentTickets));
        server.createContext("/api/student/submit", ex -> handleAuth(ex, ApiServer::studentSubmit));
        server.createContext("/api/student/resubmit", ex -> handleAuth(ex, ApiServer::studentResubmit));
        server.createContext("/api/treasurer/tickets", ex -> handleAuth(ex, ApiServer::treasurerTickets));
        server.createContext("/api/treasurer/review", ex -> handleAuth(ex, ApiServer::treasurerReview));
        server.createContext("/api/receipt", ex -> handleAuth(ex, ApiServer::receiptImage));
        server.createContext("/api/staff/tickets", ex -> handleAuth(ex, ApiServer::staffTickets));
        server.createContext("/api/roster", ex -> handleAuth(ex, ApiServer::roster));
        server.createContext("/api/secretary/register", ex -> handleAuth(ex, ApiServer::registerMember));
        server.createContext("/api/secretary/update", ex -> handleAuth(ex, ApiServer::updateMember));
        server.createContext("/api/secretary/delete", ex -> handleAuth(ex, ApiServer::deleteMember));
        server.createContext("/api/adviser/remarks", ex -> handleAuth(ex, ApiServer::adviserRemarks));
        server.createContext("/api/adviser/addremark", ex -> handleAuth(ex, ApiServer::addRemark));
        server.createContext("/api/logout", ex -> { sessions.remove(token(ex)); send(ex, 200, ok(null)); });

        server.start();
        System.out.println("OrgMate running at http://localhost:" + port);
    }

    // ---------- endpoints ----------

    private static String adviserSignup(Map<String, String> b) {
        String name = v(b, "name"), email = v(b, "email"), fid = v(b, "officerId"), pw = b.getOrDefault("password", "");
        if (name.isEmpty() || email.isEmpty() || fid.isEmpty() || pw.isEmpty())
            return err("This field cannot be empty. Please complete every field.");
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) return err("Enter a valid institutional email.");
        if (!Auth.authorizeOfficer(v(b, "code"))) return err("Invalid administration code.");
        if (!Auth.isValidPassword(pw)) return err("Password does not meet the requirements.");
        try (Connection c = DatabaseConnection.getConnection()) {
            try (PreparedStatement s = c.prepareStatement("SELECT 1 FROM faculty_accounts WHERE is_active = TRUE");
                 ResultSet r = s.executeQuery()) {
                if (r.next()) return err("An active Faculty Adviser account already exists. Only one adviser can be active at a time.");
            }
            if (exists(c, "SELECT 1 FROM faculty_accounts WHERE LOWER(institutional_email) = LOWER(?)", email))
                return err("An account with this email already exists.");
            if (exists(c, "SELECT 1 FROM faculty_accounts WHERE LOWER(faculty_id) = LOWER(?)", fid))
                return err("This Faculty ID is already registered.");
            String sql = "INSERT INTO faculty_accounts (faculty_account_id, faculty_name, faculty_id, institutional_email, "
                    + "password_hash, is_active, created_at, updated_at) VALUES (?, ?, ?, ?, ?, TRUE, NOW(), NOW())";
            try (PreparedStatement s = c.prepareStatement(sql)) {
                s.setObject(1, UUID.randomUUID());
                s.setString(2, name);
                s.setString(3, fid);
                s.setString(4, email);
                s.setString(5, BCrypt.hashpw(pw, BCrypt.gensalt(12)));
                s.executeUpdate();
            }
            return ok(null);
        } catch (Exception e) {
            System.out.println("Adviser registration failed: " + e.getMessage());
            return err("Registration failed. Check the server console for the database error.");
        }
    }

    private static String signup(Map<String, String> b) {
        boolean officer = "officer".equals(b.get("kind"));
        if (officer && "adviser".equalsIgnoreCase(v(b, "position"))) return adviserSignup(b);
        String name = v(b, "name"), sr = v(b, "srCode"), block = v(b, "block"), prog = v(b, "program"),
               year = v(b, "yearLevel"), pw = b.getOrDefault("password", "");
        if (name.isEmpty() || sr.isEmpty() || block.isEmpty() || prog.isEmpty() || year.isEmpty() || pw.isEmpty())
            return err("This field cannot be empty. Please complete every field.");
        if (!Auth.isValidSRCode(sr)) return err("Invalid SR Code format. Expected XX-XXXXX.");
        if (AccountStorage.accountExists(sr)) return err("An account with this SR Code already exists.");
        if (!Auth.isValidPassword(pw)) return err("Password does not meet the requirements.");

        Account acc;
        if (!officer) {
            acc = new Account(new RegularStudent(name, sr, block, prog), pw, year, "Regular Student");
        } else {
            String pos = v(b, "position").toLowerCase(), oid = v(b, "officerId");
            if (oid.isEmpty()) return err("Officer ID is required.");
            if (!Auth.authorizeOfficer(v(b, "code"))) return err("Invalid administration code.");
            Officer o;
            switch (pos) {
                case "secretary": o = new Secretary(name, sr, block, prog, oid); break;
                case "treasurer": o = new Treasurer(name, sr, block, prog, oid); break;
                case "president": o = new President(name, sr, block, prog, oid); break;
                case "auditor":   o = new Auditor(name, sr, block, prog, oid); break;
                default: return err("Invalid position.");
            }
            acc = new Account(o, pw, year, o.getPosition());
        }
        if (!AccountStorage.addAccount(acc))
            return err("Registration failed. Check the server console for the database error.");
        return ok(null);
    }

    private static String login(Map<String, String> b) {
        String id = v(b, "id"), pw = b.getOrDefault("password", "");
        if (id.isEmpty() || pw.isEmpty()) return err("Please complete all fields.");
        Map<String, String> u = new LinkedHashMap<>();
        if (id.contains("@")) {
            String[] f = adviserLogin(id, pw);
            if (f == null) return err("Incorrect email or password.");
            u.put("role", "adviser"); u.put("name", f[1]); u.put("id", f[2]); u.put("email", f[3]);
            u.put("facultyAccountId", f[0]);
        } else {
            if (!Auth.isValidSRCode(id)) return err("Invalid SR Code format. Expected XX-XXXXX.");
            Account a = Auth.authenticate(id, pw);
            if (a == null) {                       // accounts in the database store a BCrypt hash
                Account c = AccountStorage.findAccount(id);
                try { if (c != null && BCrypt.checkpw(pw, c.getPassword())) a = c; }
                catch (IllegalArgumentException ignored) { }
            }
            if (a == null) return err("Incorrect SR Code or Password.");
            Student s = a.getStudent();
            u.put("role", s instanceof Officer ? ((Officer) s).getPosition().toLowerCase() : "member");
            u.put("name", s.getStudentName()); u.put("id", s.getStudentID());
            u.put("block", s.getBlock()); u.put("program", s.getProgram()); u.put("year", a.getYearLevel());
            if (s instanceof Officer) u.put("officerId", ((Officer) s).getOfficerID());
        }
        String t = UUID.randomUUID().toString();
        sessions.put(t, u);
        Map<String, String> out = new LinkedHashMap<>(u);
        out.put("token", t);
        return ok(out);
    }

    // ---------- adviser accounts (direct JDBC on faculty_accounts / adviser_remarks) ----------

    private static String[] adviserLogin(String email, String pw) {
        String sql = "SELECT faculty_account_id, faculty_name, faculty_id, institutional_email, password_hash "
                + "FROM faculty_accounts WHERE LOWER(institutional_email) = LOWER(?) AND is_active = TRUE";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, email.trim());
            try (ResultSet r = s.executeQuery()) {
                if (r.next() && BCrypt.checkpw(pw, r.getString("password_hash")))
                    return new String[]{r.getString(1), r.getString(2), r.getString(3), r.getString(4)};
            }
        } catch (Exception e) { System.out.println("Adviser login error: " + e.getMessage()); }
        return null;
    }

    private static String adviserRemarks(Map<String, String> user, Map<String, String> b) {
        if (!"adviser".equals(user.get("role"))) return err("Advisers only.");
        StringBuilder sb = new StringBuilder();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("SELECT remark FROM adviser_remarks ORDER BY created_at ASC");
             ResultSet r = s.executeQuery()) {
            while (r.next()) sb.append(cl(r.getString(1))).append(ROW);
        } catch (Exception e) { return err("Could not load remarks. Check the server console."); }
        Map<String, String> o = new LinkedHashMap<>();
        o.put("remarks", sb.toString());
        return ok(o);
    }

    private static String addRemark(Map<String, String> user, Map<String, String> b) {
        if (!"adviser".equals(user.get("role"))) return err("Advisers only.");
        String text = v(b, "remark");
        if (text.isEmpty()) return err("Remarks cannot be empty.");
        String sql = "INSERT INTO adviser_remarks (remark_id, faculty_account_id, remark, created_at) VALUES (?, ?, ?, NOW())";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setObject(1, UUID.randomUUID());
            s.setObject(2, UUID.fromString(user.get("facultyAccountId")));
            s.setString(3, text);
            s.executeUpdate();
            return ok(null);
        } catch (Exception e) {
            System.out.println("Failed to save remark: " + e.getMessage());
            return err("Could not save the remark. Check the server console.");
        }
    }

    // ---------- student payments ----------

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MM/dd/yyyy");

    private static String studentTickets(Map<String, String> user, Map<String, String> b) {
        if (!"member".equals(user.get("role"))) return err("Students only.");
        return ticketsResponse(PaymentStorage.getTicketsByStudent(user.get("id")), false);
    }

    private static String ticketsResponse(List<PaymentTicket> list, boolean withLog) {
        StringBuilder sb = new StringBuilder("{\"ok\":true,\"tickets\":[");
        for (int i = 0; i < list.size(); i++) {
            PaymentTicket t = list.get(i);
            Payment p = t.getPayment();
            Map<String, String> m = new LinkedHashMap<>();
            m.put("id", t.getTicketID());
            m.put("student", t.getStudent().getStudentName());
            m.put("sr", t.getStudent().getStudentID());
            m.put("amount", String.valueOf(p.getAmount()));
            m.put("method", methodOf(p));
            m.put("date", n(p.getPaymentDate()));
            m.put("ref", n(p.getReferenceNo()));
            m.put("status", n(t.getStatus()));
            m.put("remarks", n(t.getOfficerRemarks()));
            m.put("receipt", receiptName(t.getReceiptPath()));
            m.put("collector", n(t.getCashCollectorName()));
            m.put("program", n(t.getStudent().getProgram()));
            m.put("orgs", String.join(", ", t.getOrganizations()));
            if (withLog) {
                StringBuilder log = new StringBuilder();
                for (PaymentAuditLog l : t.getAuditLogs())
                    log.append(cl(l.getAction())).append(COL).append(cl(l.getActor())).append(COL).append(cl(l.getRemarks())).append(ROW);
                m.put("log", log.toString());
            }
            if (i > 0) sb.append(',');
            sb.append(obj(m));
        }
        return sb.append("]}").toString();
    }

    // ---------- treasurer ----------

    private static String treasurerTickets(Map<String, String> user, Map<String, String> b) {
        if (!"treasurer".equals(user.get("role"))) return err("Treasurers only.");
        return ticketsResponse(PaymentStorage.getAllTickets(), false);
    }

    private static String treasurerReview(Map<String, String> user, Map<String, String> b) {
        if (!"treasurer".equals(user.get("role"))) return err("Only the Treasurer can review tickets.");
        PaymentTicket t = PaymentStorage.findTicket(v(b, "ticketId"));
        if (t == null) return err("Payment ticket not found.");
        if ("Reflected".equalsIgnoreCase(t.getStatus())) return err("This ticket is already reflected and cannot be changed.");
        if ("Rejected".equalsIgnoreCase(t.getStatus())) return err("This ticket has already been rejected.");

        Treasurer treasurer = new Treasurer(user.get("name"), user.get("id"),
                n(user.get("block")), n(user.get("program")), n(user.get("officerId")));
        String text = v(b, "text"), want, message;
        switch (v(b, "action")) {
            case "underreview":
                treasurer.markUnderReview(t); want = "Under Review"; message = "Ticket marked as Under Review."; break;
            case "reflected":
                treasurer.verifyPayment(t); want = "Reflected"; message = "Payment verified and successfully reflected."; break;
            case "reject":
                if (text.isEmpty()) return err("A rejection reason is required.");
                treasurer.rejectPayment(t, text); want = "Rejected"; message = "Payment rejected."; break;
            case "update":
                if (text.isEmpty()) return err("Update instructions are required.");
                treasurer.requestStudentUpdate(t, text); want = "Needs Update"; message = "Update request sent to the student."; break;
            default: return err("Unknown review action.");
        }
        // Treasurer restores the old status if the database save fails, so compare the result.
        if (!want.equalsIgnoreCase(t.getStatus())) return err("Could not save the status change. Check the server console.");
        Map<String, String> o = new LinkedHashMap<>();
        o.put("message", message);
        return ok(o);
    }

    // ---------- auditor / president / adviser: tickets with audit history ----------

    private static String staffTickets(Map<String, String> user, Map<String, String> b) {
        String r = user.get("role");
        if (!"auditor".equals(r) && !"president".equals(r) && !"adviser".equals(r)) return err("Not allowed for your role.");
        return ticketsResponse(PaymentStorage.getAllTickets(), true);
    }

    // ---------- secretary / president: roster ----------

    private static String roster(Map<String, String> user, Map<String, String> b) {
        String r = user.get("role");
        if (!"secretary".equals(r) && !"president".equals(r)) return err("Not allowed for your role.");
        Map<String, String> best = new HashMap<>();   // sr code -> strongest ticket status
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("SELECT LOWER(sr_code), status FROM payment_tickets");
             ResultSet rs = s.executeQuery()) {
            while (rs.next()) {
                String st = "Pending".equalsIgnoreCase(rs.getString(2)) ? "Submitted" : rs.getString(2);
                String old = best.get(rs.getString(1));
                if (old == null || rank(st) > rank(old)) best.put(rs.getString(1), st);
            }
        } catch (Exception e) {
            System.out.println("Failed to load paid students: " + e.getMessage());
            return err("Could not load the roster. Check the server console.");
        }
        ArrayList<ImportedStudent> all = StudentRosterStorage.getAllStudents();
        StringBuilder sb = new StringBuilder("{\"ok\":true,\"accounts\":\"" + AccountStorage.getAccountCount() + "\",\"members\":[");
        for (int i = 0; i < all.size(); i++) {
            ImportedStudent s = all.get(i);
            Map<String, String> m = new LinkedHashMap<>();
            m.put("id", s.getStudentID());
            m.put("n", s.getStudentName());
            m.put("p", n(s.getProgram()));
            m.put("y", n(s.getYearLevel()));
            m.put("b", n(s.getBlock()));
            String ts = best.getOrDefault(s.getStudentID().toLowerCase(), "");
            m.put("ts", ts);
            m.put("paid", String.valueOf("Reflected".equalsIgnoreCase(ts)));
            if (i > 0) sb.append(',');
            sb.append(obj(m));
        }
        return sb.append("]}").toString();
    }

    private static int rank(String s) {
        if ("Reflected".equalsIgnoreCase(s)) return 3;
        if ("Rejected".equalsIgnoreCase(s)) return 1;
        return 2;
    }

    private static Secretary secretary(Map<String, String> u) {
        return new Secretary(u.get("name"), u.get("id"), n(u.get("block")), n(u.get("program")), n(u.get("officerId")));
    }

    private static String registerMember(Map<String, String> user, Map<String, String> b) {
        if (!"secretary".equals(user.get("role"))) return err("Only the Secretary can manage member records.");
        String id = v(b, "srCode"), name = v(b, "name");
        if (id.isEmpty() || name.isEmpty()) return err("Registration failed. Check the SR Code or existing record.");
        if (!Auth.isValidSRCode(id)) return err("Invalid SR Code format. Expected XX-XXXXX.");
        if (v(b, "program").isEmpty()) return err("Please select a program.");
        boolean done = secretary(user).registerMember(new ImportedStudent(id, name, v(b, "program"), v(b, "year"), v(b, "block")));
        return done ? ok(null) : err("Registration failed. Check the SR Code or existing record.");
    }

    private static String updateMember(Map<String, String> user, Map<String, String> b) {
        if (!"secretary".equals(user.get("role"))) return err("Only the Secretary can manage member records.");
        Secretary sec = secretary(user);
        ImportedStudent old = sec.searchMemberRecords(v(b, "srCode"));
        if (old == null) return err("Student record not found.");
        boolean done = sec.updateMemberInfo(old.getStudentID(),
                pick(v(b, "name"), old.getStudentName()), pick(v(b, "program"), old.getProgram()),
                pick(v(b, "year"), old.getYearLevel()), pick(v(b, "block"), old.getBlock()));
        return done ? ok(null) : err("Could not update the member record. Check the server console.");
    }

    private static String deleteMember(Map<String, String> user, Map<String, String> b) {
        if (!"secretary".equals(user.get("role"))) return err("Only the Secretary can manage member records.");
        String id = v(b, "srCode");
        if (id.equalsIgnoreCase(user.get("id"))) return err("You can't delete your own record.");
        try (Connection c = DatabaseConnection.getConnection()) {
            if (exists(c, "SELECT 1 FROM payment_tickets WHERE LOWER(sr_code) = LOWER(?)", id))
                return err("This student has payment tickets, so the record can't be deleted. Payment history must be kept.");
            if (exists(c, "SELECT 1 FROM accounts a JOIN officer_assignments o ON o.account_id = a.account_id WHERE LOWER(a.sr_code) = LOWER(?)", id))
                return err("This student has an officer account and can't be deleted here.");
            c.setAutoCommit(false);
            try {
                run(c, "DELETE FROM accounts WHERE LOWER(sr_code) = LOWER(?)", id);
                int rows = run(c, "DELETE FROM student_roster WHERE LOWER(sr_code) = LOWER(?)", id);
                if (rows == 0) { c.rollback(); return err("Student record not found."); }
                c.commit();
                return ok(null);
            } catch (Exception e) {
                c.rollback();
                System.out.println("Failed to delete student: " + e.getMessage());
                return err("Could not delete this record. Check the server console.");
            }
        } catch (Exception e) {
            System.out.println("Failed to delete student: " + e.getMessage());
            return err("Could not delete this record. Check the server console.");
        }
    }

    private static boolean exists(Connection c, String sql, String arg) throws Exception {
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, arg);
            try (ResultSet r = s.executeQuery()) { return r.next(); }
        }
    }

    private static int run(Connection c, String sql, String arg) throws Exception {
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, arg);
            return s.executeUpdate();
        }
    }

    // ---------- student submit / resubmit ----------

    private static String studentSubmit(Map<String, String> user, Map<String, String> b) {
        if (!"member".equals(user.get("role"))) return err("Only students can submit payments.");
        String sr = user.get("id"), name = user.get("name"), program = user.get("program"), block = user.get("block");
        if (PaymentStorage.hasActiveTicket(sr))
            return err("You already have a payment ticket awaiting review or update. Please check your Payment History.");
        boolean jpcs = "true".equals(v(b, "jpcs"));
        String method = v(b, "method"), date = v(b, "date"), ref = v(b, "ref"),
               f1 = v(b, "f1"), f2 = v(b, "f2"), receipt = v(b, "receipt");
        String problem = checkDetails(method, date, ref, f1, f2, receipt, true);
        if (problem != null) return err(problem);

        ArrayList<String> orgs;
        try { orgs = MembershipFeeCalculator.getOrganizations(program); }
        catch (IllegalArgumentException e) { return err(e.getMessage()); }
        if (jpcs) orgs.add("JPCS");
        double amount = MembershipFeeCalculator.calculateTotal(program, jpcs);
        if (ref.isEmpty()) ref = "N/A";                 // cash payments have no reference number

        Payment p;
        switch (method) {
            case "GCash": p = new GCashPayment(amount, date, "Submitted", ref, f1); break;
            case "Maya":  p = new MayaPayment(amount, date, "Submitted", ref, f1, f2); break;
            case "Bank":  p = new BankPayment(amount, date, "Submitted", ref, f1); break;
            default:      p = new CashPayment(amount, date, "Submitted");
        }
        String id = PaymentStorage.generateTicketID();
        String stored = withImage(receipt, v(b, "img"));
        if (stored == null) return err("The receipt image is too large. Please use a smaller photo.");
        PaymentTicket t = new PaymentTicket(id, new RegularStudent(name, sr, block, program), p, orgs,
                stored, "Cash".equals(method) ? f1 : null);
        if (!PaymentStorage.addTicket(t)) return err("Could not save the payment ticket. Check the server console.");
        Map<String, String> o = new LinkedHashMap<>();
        o.put("ticketId", id);
        o.put("amount", String.valueOf(amount));
        return ok(o);
    }

    private static String studentResubmit(Map<String, String> user, Map<String, String> b) {
        if (!"member".equals(user.get("role"))) return err("Only students can update tickets.");
        String sr = user.get("id");
        PaymentTicket t = PaymentStorage.findTicket(v(b, "ticketId"));
        if (t == null || !t.getStudent().getStudentID().equalsIgnoreCase(sr)) return err("Payment ticket not found.");
        if (!t.canStudentEdit())
            return err("Only tickets with status Needs Update can be edited. All other tickets are locked.");
        Payment p = t.getPayment();
        String method = methodOf(p), date = v(b, "date"), ref = v(b, "ref"),
               f1 = v(b, "f1"), f2 = v(b, "f2"), receipt = v(b, "receipt");
        String problem = checkDetails(method, date, ref, f1, f2, receipt, false);
        if (problem != null) return err(problem);

        if (p instanceof GCashPayment) ((GCashPayment) p).setGcashNo(f1);
        if (p instanceof MayaPayment) { ((MayaPayment) p).setMayaNumber(f1); ((MayaPayment) p).setTransactionID(f2); }
        if (p instanceof BankPayment && !f1.isEmpty()) ((BankPayment) p).setBankName(f1);
        if (p instanceof CashPayment) t.updateCashCollectorName(f1);
        String stored = withImage(receipt, v(b, "img"));
        if (stored == null) return err("The receipt image is too large. Please use a smaller photo.");
        t.updateReceiptPath(stored);
        t.updatePaymentDetails(date, ref.isEmpty() ? "N/A" : ref);
        if (!PaymentStorage.resubmitTicket(t, sr, user.get("name"), "Corrections submitted. Awaiting officer review."))
            return err("Could not resubmit the ticket. Check the server console.");
        return ok(null);
    }

    /** Same required-field rules as the console app; returns an error message or null. */
    private static String checkDetails(String method, String date, String ref, String f1, String f2,
                                       String receipt, boolean bankRequired) {
        try { LocalDate.parse(date, DATE_FMT); } catch (Exception e) { return "Invalid payment date. Use MM/DD/YYYY."; }
        if (!method.equals("Cash") && ref.isEmpty()) return "Reference / Receipt Number is required.";
        switch (method) {
            case "GCash": if (f1.isEmpty()) return "GCash number is required."; break;
            case "Maya":  if (f1.isEmpty() || f2.isEmpty()) return "Maya details are required."; break;
            case "Bank":  if (bankRequired && f1.isEmpty()) return "Bank name is required."; break;
            case "Cash":  if (f1.isEmpty()) return "Cash collector name is required."; break;
            default: return "Invalid payment method.";
        }
        if (receipt.isEmpty()) return "Receipt image is required.";
        if (!receipt.toLowerCase().matches(".*\\.(jpg|jpeg|png)")) return "Invalid receipt format. Please use JPG, JPEG, or PNG.";
        return null;
    }

    private static String methodOf(Payment p) {
        if (p instanceof GCashPayment) return "GCash";
        if (p instanceof MayaPayment) return "Maya";
        if (p instanceof BankPayment) return "Bank";
        return "Cash";
    }

    private static String n(String s) { return s == null ? "" : s; }

    // receipt_path holds "file name|data:image/jpeg;base64,..." (the picture itself)
    private static String withImage(String name, String img) {
        if (img == null || !img.startsWith("data:image/")) return name;
        if (img.length() > 3_000_000) return null;
        return name + "|" + img;
    }

    private static String receiptName(String path) {
        String s = n(path);
        int k = s.indexOf('|');
        return k < 0 ? s : s.substring(0, k);
    }

    private static String receiptImage(Map<String, String> user, Map<String, String> b) {
        String r = user.get("role");
        if (!"treasurer".equals(r) && !"auditor".equals(r)) return err("Not allowed for your role.");
        String path = "";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement("SELECT receipt_path FROM payment_tickets WHERE ticket_id = ?")) {
            s.setObject(1, UUID.fromString(v(b, "ticketId")));
            try (ResultSet rs = s.executeQuery()) {
                if (!rs.next()) return err("Payment ticket not found.");
                path = n(rs.getString(1));
            }
        } catch (Exception e) {
            System.out.println("Failed to load receipt: " + e.getMessage());
            return err("Could not load the receipt. Check the server console.");
        }
        int k = path.indexOf('|');
        Map<String, String> o = new LinkedHashMap<>();
        o.put("name", k < 0 ? path : path.substring(0, k));
        o.put("img", k < 0 ? "" : path.substring(k + 1));
        return ok(o);
    }
    private static String pick(String a, String fallback) { return a.isEmpty() ? fallback : a; }
    private static String cl(String s) { return n(s).replace(ROW, " ").replace(COL, " "); }

    // ---------- helpers ----------

    interface Handler { String run(Map<String, String> body); }

    private static void handle(HttpExchange ex, Handler h) throws IOException {
        if (!ex.getRequestMethod().equals("POST")) { send(ex, 405, err("POST only.")); return; }
        String raw = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String res;
        try { res = h.run(parse(raw)); } catch (Exception e) { res = err("Server error: " + e.getMessage()); }
        send(ex, 200, res);
    }

    interface AuthHandler { String run(Map<String, String> user, Map<String, String> body); }

    private static void handleAuth(HttpExchange ex, AuthHandler h) throws IOException {
        if (!ex.getRequestMethod().equals("POST")) { send(ex, 405, err("POST only.")); return; }
        Map<String, String> user = sessions.get(token(ex));
        if (user == null) { send(ex, 401, err("Please log in again.")); return; }
        String raw = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String res;
        try { res = h.run(user, parse(raw)); } catch (Exception e) { res = err("Server error: " + e.getMessage()); }
        send(ex, 200, res);
    }

    private static String obj(Map<String, String> data) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, String> e : data.entrySet()) {
            if (!first) sb.append(',');
            first = false;
            sb.append('"').append(e.getKey()).append("\":\"").append(esc(e.getValue())).append('"');
        }
        return sb.append('}').toString();
    }

    private static String token(HttpExchange ex) {
        String h = ex.getRequestHeaders().getFirst("Authorization");
        return h != null && h.startsWith("Bearer ") ? h.substring(7) : "";
    }

    private static String v(Map<String, String> b, String k) { return b.getOrDefault(k, "").trim(); }

    private static Map<String, String> parse(String json) {
        Map<String, String> m = new HashMap<>();
        int i = 0, n = json.length();
        while (i < n) {
            int k = json.indexOf('"', i);
            if (k < 0) break;
            int e = endQuote(json, k + 1);
            if (e < 0) break;
            String key = json.substring(k + 1, e);
            int c = e + 1;
            while (c < n && Character.isWhitespace(json.charAt(c))) c++;
            if (c < n && json.charAt(c) == ':') {
                c++;
                while (c < n && Character.isWhitespace(json.charAt(c))) c++;
                if (c < n && json.charAt(c) == '"') {
                    int e2 = endQuote(json, c + 1);
                    if (e2 < 0) break;
                    m.put(key, unescape(json.substring(c + 1, e2)));
                    i = e2 + 1;
                    continue;
                }
            }
            i = e + 1;
        }
        return m;
    }

    private static int endQuote(String s, int from) {
        for (int j = from; j < s.length(); j++) {
            char ch = s.charAt(j);
            if (ch == '\\') j++;
            else if (ch == '"') return j;
        }
        return -1;
    }

    private static String unescape(String s) {
        if (s.indexOf('\\') < 0) return s;
        StringBuilder sb = new StringBuilder();
        for (int j = 0; j < s.length(); j++) {
            char ch = s.charAt(j);
            if (ch != '\\' || j + 1 >= s.length()) { sb.append(ch); continue; }
            char nx = s.charAt(++j);
            switch (nx) {
                case 'n': sb.append('\n'); break;
                case 'r': sb.append('\r'); break;
                case 't': sb.append('\t'); break;
                case 'u':
                    if (j + 4 < s.length()) { sb.append((char) Integer.parseInt(s.substring(j + 1, j + 5), 16)); j += 4; }
                    break;
                default: sb.append(nx);
            }
        }
        return sb.toString();
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ").replace("\t", " ");
    }

    private static String ok(Map<String, String> data) {
        StringBuilder sb = new StringBuilder("{\"ok\":true");
        if (data != null) data.forEach((k, val) -> sb.append(",\"").append(k).append("\":\"").append(esc(val)).append("\""));
        return sb.append("}").toString();
    }

    private static String err(String msg) { return "{\"ok\":false,\"error\":\"" + esc(msg) + "\"}"; }

    private static void send(HttpExchange ex, int code, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(code, b.length);
        ex.getResponseBody().write(b);
        ex.close();
    }
}