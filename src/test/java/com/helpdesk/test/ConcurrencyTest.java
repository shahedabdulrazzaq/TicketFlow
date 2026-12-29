package com.helpdesk.test;

import com.helpdesk.client.ClientConnection;
import com.helpdesk.model.TicketPriority;
import com.helpdesk.model.TicketStatus;
import com.helpdesk.protocol.Category;
import com.helpdesk.protocol.Command;
import com.helpdesk.protocol.Request;
import com.helpdesk.protocol.Response;
import com.helpdesk.protocol.Role;
import com.helpdesk.server.HelpDeskServer;
import com.helpdesk.server.TicketManager;
import com.helpdesk.server.TicketRepository;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Starts a real server (without MySQL) and sends requests from many TCP clients at the same moment. */
public class ConcurrencyTest {
    private static final int CLIENTS = 50;
    private static final int ROUNDS = 100;
    private static int port;
    private static int failures;

    /** Behaves like a database that can be told to fail. */
    private static class FakeRepository implements TicketRepository {
        private volatile boolean fail;

        @Override
        public void claimTicket(int ticketId, int technicianId) {
            if (fail) {
                throw new IllegalStateException("simulated database failure");
            }
        }
    }

    public static void main(String[] args) throws Exception {
        Logger.getLogger("").setLevel(Level.OFF);
        FakeRepository repository = new FakeRepository();
        HelpDeskServer server = new HelpDeskServer(0, new TicketManager(repository)); // 0 = any free port
        port = server.getPort();
        new Thread(server::start).start();
        try {
            sameTicket();
            manyTickets();
            busyTechnician();
            rules();
            databaseFailure(repository);
            brokenClient();
            check("No deadlock", ManagementFactory.getThreadMXBean().findDeadlockedThreads() == null);
        } finally {
            server.stop();
        }
        System.out.println(failures == 0 ? "ALL TESTS PASSED" : failures + " TEST(S) FAILED");
        System.exit(failures);
    }

    /** Many technicians claim the same ticket together: exactly one may win. */
    private static void sameTicket() throws Exception {
        ClientConnection user = login(1, Role.USER);
        List<ClientConnection> technicians = loginTechnicians(100);
        boolean correct = true;
        for (int round = 0; round < ROUNDS; round++) {
            int id = createTicket(user);
            List<Callable<Response>> jobs = new ArrayList<>();
            for (ClientConnection t : technicians) {
                jobs.add(() -> t.send(Request.claimTicket(id)));
            }
            List<Response> answers = runTogether(jobs);
            int winners = 0;
            for (int i = 0; i < CLIENTS; i++) {
                if (answers.get(i).success()) {
                    winners++;
                    resolve(technicians.get(i), id);
                }
            }
            correct &= winners == 1 && count(answers, "TicketAlreadyClaimedException") == CLIENTS - 1;
        }
        check(CLIENTS + " technicians, 1 ticket, " + ROUNDS + " rounds: always 1 winner", correct);
        technicians.forEach(ClientConnection::close);
        user.close();
    }

    /** Half claim the oldest ticket and half claim by id, until nothing is left. */
    private static void manyTickets() throws Exception {
        ClientConnection user = login(1, Role.USER);
        List<Integer> created = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            created.add(createTicket(user));
        }
        Queue<Integer> claimed = new ConcurrentLinkedQueue<>();
        List<ClientConnection> technicians = loginTechnicians(200);
        List<Callable<Response>> jobs = new ArrayList<>();
        for (int i = 0; i < CLIENTS; i++) {
            ClientConnection t = technicians.get(i);
            boolean byId = i % 2 == 0;
            jobs.add(() -> claimUntilEmpty(t, byId, claimed));
        }
        runTogether(jobs);
        check("500 tickets, " + CLIENTS + " technicians: no ticket lost or claimed twice",
                claimed.size() == 500 && new HashSet<>(claimed).equals(new HashSet<>(created)));
        technicians.forEach(ClientConnection::close);
        user.close();
    }

    private static Response claimUntilEmpty(ClientConnection t, boolean byId, Queue<Integer> claimed) throws Exception {
        while (true) {
            Request request = Request.of(Command.CLAIM_NEXT);
            if (byId) {
                Response open = t.send(Request.of(Command.LIST_OPEN));
                if (open.tickets().isEmpty()) {
                    return null;
                }
                request = Request.claimTicket(open.tickets().get(0).id());
            }
            Response response = t.send(request);
            if (response.success() && response.tickets().isEmpty()) {
                return null; // nothing is waiting
            }
            if (response.success()) {
                int id = response.tickets().get(0).id();
                claimed.add(id);
                resolve(t, id);
            } // else: another technician was faster, so try again
        }
    }

    /** One technician claims 10 tickets from 10 windows together: only MAX_ACTIVE are allowed. */
    private static void busyTechnician() throws Exception {
        ClientConnection user = login(1, Role.USER);
        List<ClientConnection> windows = new ArrayList<>();
        List<Callable<Response>> jobs = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            ClientConnection window = login(300, Role.TECHNICIAN);
            windows.add(window);
            int id = createTicket(user);
            jobs.add(() -> window.send(Request.claimTicket(id)));
        }
        List<Response> answers = runTogether(jobs);
        long accepted = answers.stream().filter(Response::success).count();
        check("One technician gets at most " + TicketRepository.MAX_ACTIVE + " active tickets",
                accepted == TicketRepository.MAX_ACTIVE
                        && count(answers, "TechnicianBusyException") == 10 - TicketRepository.MAX_ACTIVE);
        windows.forEach(ClientConnection::close);
        user.close();
    }

    private static void rules() throws Exception {
        ClientConnection user = login(1, Role.USER);
        ClientConnection technician = login(400, Role.TECHNICIAN);
        ClientConnection other = login(401, Role.TECHNICIAN);
        int id = createTicket(user);

        check("A normal user cannot claim", !user.send(Request.claimTicket(id)).success());
        technician.send(Request.claimTicket(id));
        check("ASSIGNED cannot jump to CLOSED", "InvalidStatusTransitionException".equals(
                technician.send(Request.updateStatus(id, TicketStatus.CLOSED)).errorType()));
        check("Another technician cannot change the ticket",
                !other.send(Request.updateStatus(id, TicketStatus.IN_PROGRESS)).success());
        check("An empty title is rejected", "InvalidTicketException".equals(user.send(Request.createTicket(
                Category.SOFTWARE, " ", "", TicketPriority.LOW, "Word", "2021")).errorType()));
        user.close();
        technician.close();
        other.close();
    }

    /** If saving fails, the ticket must be free again. */
    private static void databaseFailure(FakeRepository repository) throws Exception {
        ClientConnection user = login(1, Role.USER);
        ClientConnection technician = login(500, Role.TECHNICIAN);
        int id = createTicket(user);
        repository.fail = true;
        boolean rejected = !technician.send(Request.claimTicket(id)).success();
        repository.fail = false;
        check("A failed save is undone", rejected && technician.send(Request.claimTicket(id)).success());
        user.close();
        technician.close();
    }

    /** Random bytes and a sudden disconnect must not hurt the server. */
    private static void brokenClient() throws Exception {
        try (Socket socket = new Socket("localhost", port)) {
            socket.getOutputStream().write("this is not our protocol".getBytes());
        }
        ClientConnection user = login(1, Role.USER);
        check("The server survives a broken client", user.send(Request.of(Command.LIST_OPEN)).success());
        user.close();
    }

    // ---- helpers ----

    /** Runs all jobs from the same starting moment and waits for the answers. */
    private static List<Response> runTogether(List<Callable<Response>> jobs) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(jobs.size());
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Future<Response>> futures = new ArrayList<>();
        for (Callable<Response> job : jobs) {
            futures.add(pool.submit(() -> {
                startSignal.await();
                return job.call();
            }));
        }
        startSignal.countDown();
        List<Response> answers = new ArrayList<>();
        for (Future<Response> future : futures) {
            answers.add(future.get(60, TimeUnit.SECONDS));
        }
        pool.shutdown();
        return answers;
    }

    private static ClientConnection login(int id, Role role) throws IOException {
        ClientConnection connection = new ClientConnection("localhost", port);
        connection.send(Request.login(id, role));
        return connection;
    }

    private static List<ClientConnection> loginTechnicians(int firstId) throws IOException {
        List<ClientConnection> list = new ArrayList<>();
        for (int i = 0; i < CLIENTS; i++) {
            list.add(login(firstId + i, Role.TECHNICIAN));
        }
        return list;
    }

    private static int createTicket(ClientConnection user) throws IOException {
        return user.send(Request.createTicket(Category.HARDWARE, "Printer", "No power",
                TicketPriority.HIGH, "Printer", "Lab 2")).tickets().get(0).id();
    }

    private static void resolve(ClientConnection technician, int id) throws IOException {
        technician.send(Request.updateStatus(id, TicketStatus.IN_PROGRESS));
        technician.send(Request.updateStatus(id, TicketStatus.RESOLVED));
    }

    private static long count(List<Response> answers, String errorType) {
        return answers.stream().filter(r -> errorType.equals(r.errorType())).count();
    }

    private static void check(String name, boolean passed) {
        System.out.println((passed ? "[PASS] " : "[FAIL] ") + name);
        if (!passed) {
            failures++;
        }
    }
}
