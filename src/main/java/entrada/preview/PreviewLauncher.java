package entrada.preview;

import entrada.controller.admin.AdminDashboardController;
import entrada.controller.attendee.AttendeeDashboardController;
import entrada.controller.home.HomeController;
import entrada.model.booking.Booking;
import entrada.model.booking.Payment;
import entrada.model.event.Event;
import entrada.model.event.TicketTier;
import entrada.model.event.Venue;
import entrada.model.itinerary.SavedEvent;
import entrada.model.user.Attendee;
import entrada.model.user.EventOrganizer;
import entrada.model.user.SystemAdministrator;
import entrada.model.user.User;
import entrada.navigation.Page;
import entrada.navigation.SceneManager;
import entrada.service.DashboardService;
import entrada.session.UserSession;
import entrada.ui.admin.AdminDashboardPage;
import entrada.ui.attendee.AttendeeDashboardPage;
import entrada.ui.home.HomePage;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PreviewLauncher extends Application {
    @Override
    public void start(Stage stage) {
        PreviewData data = PreviewData.create();
        UserSession session = new UserSession();
        SceneManager sceneManager = new SceneManager(stage, session);
        DashboardService dashboardService = new DashboardService();

        HomeController homeController = new HomeController(sceneManager, session, data.events);
        AttendeeDashboardController attendeeController = new AttendeeDashboardController(session, dashboardService,
                data.bookings, data.payments, data.savedEvents);
        AdminDashboardController adminController = new AdminDashboardController(session, dashboardService, data.users,
                data.events, data.venues, data.bookings);

        sceneManager.registerPage(Page.LOGIN, () -> previewChooser(sceneManager, session, data));
        sceneManager.registerPage(Page.HOME, () -> new HomePage(homeController).getView());
        sceneManager.registerPage(Page.ATTENDEE_DASHBOARD,
                () -> new AttendeeDashboardPage(sceneManager, session, attendeeController).getView());
        sceneManager.registerPage(Page.ADMIN_DASHBOARD,
                () -> new AdminDashboardPage(sceneManager, session, adminController).getView());

        stage.setTitle("ENTRADA Preview");
        stage.setMinWidth(900);
        stage.setMinHeight(650);
        stage.setScene(new Scene(new StackPane(), 1100, 750));
        sceneManager.showPage(Page.LOGIN);
    }

    private VBox previewChooser(SceneManager sceneManager, UserSession session, PreviewData data) {
        Label title = new Label("ENTRADA Development Preview");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        Label details = new Label("Choose an in-memory role to preview the shared Home Page and dashboard.");
        Button attendee = new Button("Preview as Attendee");
        attendee.setOnAction(event -> {
            session.setCurrentUser(data.attendee);
            sceneManager.showPage(Page.HOME);
        });
        Button administrator = new Button("Preview as Administrator");
        administrator.setOnAction(event -> {
            session.setCurrentUser(data.administrator);
            sceneManager.showPage(Page.HOME);
        });
        VBox chooser = new VBox(12, title, details, attendee, administrator);
        chooser.setPadding(new Insets(30));
        chooser.setStyle("-fx-background-color: white;");
        return chooser;
    }

    private static class PreviewData {
        private final Attendee attendee;
        private final SystemAdministrator administrator;
        private final List<User> users;
        private final List<Event> events;
        private final List<Venue> venues;
        private final List<Booking> bookings;
        private final List<Payment> payments;
        private final List<SavedEvent> savedEvents;

        private PreviewData(Attendee attendee, SystemAdministrator administrator, List<User> users, List<Event> events,
                            List<Venue> venues, List<Booking> bookings, List<Payment> payments,
                            List<SavedEvent> savedEvents) {
            this.attendee = attendee;
            this.administrator = administrator;
            this.users = users;
            this.events = events;
            this.venues = venues;
            this.bookings = bookings;
            this.payments = payments;
            this.savedEvents = savedEvents;
        }

        private static PreviewData create() {
            Attendee attendee = new Attendee("Mona Attendee", "mona@entrada.test", "preview-password");
            Attendee secondAttendee = new Attendee("Kareem Visitor", "kareem@entrada.test", "preview-password");
            SystemAdministrator administrator = new SystemAdministrator("Salma Administrator", "salma@entrada.test", "preview-password");
            EventOrganizer organizer = new EventOrganizer("Cairo Events", "events@entrada.test", "preview-password", "Cairo Events Co.");

            Venue hall = new Venue("Zewail City Hall", "6th of October, Giza", 200);
            Venue theatre = new Venue("Campus Theatre", "6th of October, Giza", 120);
            LocalDateTime now = LocalDateTime.now();
            Event upcoming = publishedEvent("JavaFX Workshop", "A practical JavaFX workshop.",
                    entrada.enums.EventCategory.WORKSHOP, now.plusDays(10), organizer, hall, new BigDecimal("150"));
            Event festival = publishedEvent("Campus Music Festival", "An outdoor student festival.",
                    entrada.enums.EventCategory.FESTIVAL, now.plusDays(20), organizer, theatre, new BigDecimal("80"));
            Event past = publishedEvent("OOAD Seminar", "A completed OOAD seminar.",
                    entrada.enums.EventCategory.CONFERENCE, now.minusDays(40), organizer, hall, new BigDecimal("100"));
            past.complete();

            Booking upcomingBooking = confirmedBooking(attendee, upcoming, 1);
            Booking pastBooking = confirmedBooking(attendee, past, 1);
            pastBooking.getTickets().getFirst().markUsed();
            Booking otherBooking = confirmedBooking(secondAttendee, festival, 1);
            Payment completedPayment = new Payment(pastBooking, pastBooking.getTotalAmount(), entrada.enums.PaymentMethod.CARD);
            completedPayment.complete();

            return new PreviewData(attendee, administrator, List.of(attendee, secondAttendee, administrator, organizer),
                    List.of(upcoming, festival, past), List.of(hall, theatre),
                    List.of(upcomingBooking, pastBooking, otherBooking), List.of(completedPayment),
                    List.of(new SavedEvent(attendee, upcoming), new SavedEvent(attendee, festival)));
        }

        private static Event publishedEvent(String title, String description, entrada.enums.EventCategory category,
                                            LocalDateTime start, EventOrganizer organizer, Venue venue, BigDecimal price) {
            Event event = new Event(title, description, category, start, start.plusHours(2), organizer, venue);
            event.addTicketTier(new TicketTier("General", price, 100));
            event.publish();
            return event;
        }

        private static Booking confirmedBooking(Attendee attendee, Event event, int quantity) {
            Booking booking = new Booking(attendee, event);
            booking.issueTickets(event.getTicketTiers().getFirst(), quantity);
            booking.confirm();
            return booking;
        }
    }
}
