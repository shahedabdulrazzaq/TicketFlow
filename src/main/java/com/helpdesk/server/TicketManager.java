package com.helpdesk.server;

import com.helpdesk.exceptions.InvalidStatusTransitionException;
import com.helpdesk.exceptions.TechnicianBusyException;
import com.helpdesk.exceptions.TicketAlreadyClaimedException;
import com.helpdesk.model.HardwareTicket;
import com.helpdesk.model.SoftwareTicket;
import com.helpdesk.model.SupportTicket;
import com.helpdesk.model.TicketPriority;
import com.helpdesk.model.TicketStatus;
import com.helpdesk.protocol.Category;
import com.helpdesk.protocol.Role;
import com.helpdesk.protocol.TicketInfo;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/** One object shared by all ClientHandler threads, so every method must be thread-safe. */
public class TicketManager {
    /** Tickets waiting for a technician, oldest first. */
    private final Queue<SupportTicket> unassigned = new ConcurrentLinkedQueue<>();
    /** Every ticket by id. */
    private final Map<Integer, SupportTicket> tickets = new ConcurrentHashMap<>();
    /** The assignment lock of each ticket: null = free, otherwise its technician. */
    private final Map<Integer, AtomicReference<Integer>> owners = new ConcurrentHashMap<>();
    /** How many active tickets (ASSIGNED or IN_PROGRESS) each technician has now. */
    private final Map<Integer, AtomicInteger> activeTickets = new ConcurrentHashMap<>();
    private final AtomicInteger lastId = new AtomicInteger();
    private final TicketRepository repository;

    /** Rebuilds the state from the saved tickets. */
    public TicketManager(TicketRepository repository) throws SQLException {
        this.repository = repository;
        for (SupportTicket t : repository.findAll()) {
            lastId.accumulateAndGet(t.getId(), Math::max);
            register(t);
            if (t.getStatus() == TicketStatus.OPEN) {
                unassigned.add(t);
            } else if (t.getStatus() == TicketStatus.ASSIGNED || t.getStatus() == TicketStatus.IN_PROGRESS) {
                activeCount(t.getTechnicianId()).incrementAndGet();
            }
        }
    }

    TicketInfo createTicket(Category category, String title, String description, TicketPriority priority,
                            String item, String itemInfo, int createdBy) throws SQLException {
        require(category != null && priority != null, "Category and priority are required");
        require(item != null && !item.isBlank(), "Device or software name is required");
        // The same limits as the columns in campus_helpdesk.sql
        require(fits(title, 150) && fits(description, 5000) && fits(item, 100) && fits(itemInfo, 50),
                "One of the texts is too long");
        String text = description == null ? "" : description;
        int id = lastId.incrementAndGet(); // atomic: two threads never get the same id
        SupportTicket ticket = category == Category.HARDWARE
                ? new HardwareTicket(id, title, text, priority, createdBy, item, itemInfo)
                : new SoftwareTicket(id, title, text, priority, createdBy, item, itemInfo);
        repository.insert(ticket);
        TicketInfo info = TicketInfo.from(ticket);
        register(ticket);
        unassigned.add(ticket); // last step: from here on technicians can see it
        return info;
    }

    /** Claims one specific ticket. If many technicians try together, exactly one succeeds. */
    TicketInfo claimTicket(int ticketId, int technician) throws Exception {
        SupportTicket ticket = find(ticketId);
        reserveTechnician(technician);
        boolean assigned = false;
        try {
            if (!tryLock(ticket, technician)) {
                throw new TicketAlreadyClaimedException("Ticket #" + ticketId + " was already claimed");
            }
            completeAssignment(ticket, technician);
            assigned = true;
            return TicketInfo.from(ticket);
        } finally {
            if (!assigned) {
                activeCount(technician).decrementAndGet(); // failed, so it does not count
            }
        }
    }

    /** Claims the oldest waiting ticket, or returns null if there is none. */
    TicketInfo claimNext(int technician) throws Exception {
        reserveTechnician(technician);
        boolean assigned = false;
        try {
            for (SupportTicket ticket : unassigned) { // from oldest to newest
                // Someone may have claimed it a moment ago; then try the next one.
                if (tryLock(ticket, technician)) {
                    completeAssignment(ticket, technician);
                    assigned = true;
                    return TicketInfo.from(ticket);
                }
            }
            return null;
        } finally {
            if (!assigned) {
                activeCount(technician).decrementAndGet();
            }
        }
    }

    /** Only the technician who owns the ticket may change it. A RESOLVED ticket may be reopened. */
    TicketInfo updateStatus(int ticketId, TicketStatus next, int technician) throws Exception {
        SupportTicket ticket = find(ticketId);
        require(Objects.equals(technician, owners.get(ticketId).get()), "This ticket is not assigned to you");
        synchronized (ticket) { // "check then change" must be one step
            TicketStatus current = ticket.getStatus();
            // A ticket becomes ASSIGNED only by claiming it.
            if (!current.canMoveTo(next) || next == TicketStatus.ASSIGNED) {
                throw new InvalidStatusTransitionException("Cannot move from " + current + " to " + next);
            }
            boolean reopening = current == TicketStatus.RESOLVED && next == TicketStatus.IN_PROGRESS;
            if (reopening) {
                reserveTechnician(technician); // it counts as an active ticket again
            }
            try {
                repository.updateStatus(ticketId, next); // database first: if it fails, memory is unchanged
            } catch (SQLException | RuntimeException e) {
                if (reopening) {
                    activeCount(technician).decrementAndGet();
                }
                throw e;
            }
            ticket.changeStatus(next);
            if (next == TicketStatus.RESOLVED) {
                activeCount(technician).decrementAndGet();
            }
            return TicketInfo.from(ticket);
        }
    }

    /** The person's name, or null if this id does not exist. */
    String findName(int userId, Role role) throws SQLException {
        return repository.findName(userId, role);
    }

    List<TicketInfo> listOpen() {
        return unassigned.stream().map(TicketInfo::from)
                .filter(t -> t.status() == TicketStatus.OPEN).toList();
    }

    /** Tickets the user created or, for a technician, is responsible for. */
    List<TicketInfo> listFor(int userId, boolean asTechnician) {
        return tickets.values().stream().map(TicketInfo::from)
                .filter(t -> asTechnician ? Objects.equals(t.technicianId(), userId) : t.createdBy() == userId)
                .toList();
    }

    /** The atomic assignment lock: succeeds only if the ticket has no owner yet. */
    private boolean tryLock(SupportTicket ticket, int technician) {
        return owners.get(ticket.getId()).compareAndSet(null, technician);
    }

    private AtomicInteger activeCount(int technician) {
        return activeTickets.computeIfAbsent(technician, id -> new AtomicInteger());
    }

    /** Atomic: adds one active ticket, but never goes above the limit. */
    private void reserveTechnician(int technician) throws TechnicianBusyException {
        int before = activeCount(technician).getAndUpdate(n -> n < TicketRepository.MAX_ACTIVE ? n + 1 : n);
        if (before >= TicketRepository.MAX_ACTIVE) {
            throw new TechnicianBusyException("Technician #" + technician + " already has "
                    + TicketRepository.MAX_ACTIVE + " active tickets");
        }
    }

    /** Called only by the thread that won the lock. */
    private void completeAssignment(SupportTicket ticket, int technician) throws Exception {
        try {
            repository.claimTicket(ticket.getId(), technician);
        } catch (Exception e) {
            // Not saved, so open the lock again. The ticket has not left the queue.
            owners.get(ticket.getId()).set(null);
            throw e;
        }
        synchronized (ticket) {
            ticket.setTechnicianId(technician);
            ticket.changeStatus(TicketStatus.ASSIGNED);
        }
        unassigned.remove(ticket);
    }

    private void register(SupportTicket ticket) {
        owners.put(ticket.getId(), new AtomicReference<>(ticket.getTechnicianId()));
        tickets.put(ticket.getId(), ticket);
    }

    private SupportTicket find(int ticketId) {
        SupportTicket ticket = tickets.get(ticketId);
        require(ticket != null, "Ticket #" + ticketId + " does not exist");
        return ticket;
    }

    private static boolean fits(String text, int maxLength) {
        return text == null || text.length() <= maxLength;
    }

    /** Used to reject bad requests with a clear message. */
    static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
