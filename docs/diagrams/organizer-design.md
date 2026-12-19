# Organizer System Design Diagrams

## SD-01: Organizer Home and Read-only Event Details

```plantuml
@startuml
title SD-01 Organizer Home and Read-only Event Details

actor Organizer
participant "HomePage" as Home
participant "HomeController" as HomeCtrl
participant "EventService" as EventSvc
participant "EventRepository" as EventRepo
database "events.json" as JSON
participant "EventController" as EventCtrl
participant "SceneManager" as Scenes
participant "EventDetailsView" as Details

Organizer -> Home : open Home
Home -> HomeCtrl : getFeaturedEvents() / getUpcomingEvents()
HomeCtrl -> EventSvc : getPublishedEvents()
EventSvc -> EventRepo : findPublishedEvents()
EventRepo -> JSON : read events
JSON --> EventRepo : event rows
EventRepo --> EventSvc : published EventData list
EventSvc --> HomeCtrl : published events

HomeCtrl -> HomeCtrl : filter organizerId = current user\nand start > now
HomeCtrl --> Home : organizer's published upcoming events

Organizer -> Home : click View Details
Home -> HomeCtrl : openEventDetails(eventId)
HomeCtrl -> EventCtrl : openEventDetailsFrom(eventId, HOME)
EventCtrl -> Scenes : showPage(EVENT_DETAILS)
Scenes --> Details : create EventDetailsView

Details -> EventCtrl : getSelectedEvent()
EventCtrl -> EventSvc : getEventById(eventId)
EventSvc -> EventRepo : findById(eventId)
EventRepo -> JSON : read events
JSON --> EventRepo : event row
EventRepo --> EventSvc : EventData
EventSvc --> EventCtrl : EventData
EventCtrl --> Details : selected event

Details -> Details : if organizer: hide Save and Book controls
Details --> Organizer : read-only event details
@enduml
```

## SD-02: Organizer Dashboard

```plantuml
@startuml
title SD-02 Organizer Dashboard

actor Organizer
participant "OrganizerDashboardPage" as Page
participant "OrganizerDashboardController" as Ctrl
participant "DashboardService" as Dash
database "events.json" as JSON

Organizer -> Page : open Organizer Dashboard
Page -> Ctrl : isOrganizerSession()
Ctrl --> Page : true

Page -> Ctrl : getTotalEventCount() / getPublishedEventCount()\n/ getTotalRevenue()
Ctrl -> Dash : getOrganizerStatistics(organizerId, now)
Dash -> JSON : readArray(EVENTS_FILE)
JSON --> Dash : event rows

Dash -> Dash : filter organizerId\ncount events/status/tickets/revenue\nbucket createdAt by month/category
Dash --> Ctrl : OrganizerStatistics
Ctrl --> Page : cards and charts data

Page -> Ctrl : getManagedEventSummaries()
Ctrl -> Dash : getOrganizerEventSummariesFromStorage(organizerId)
Dash -> JSON : readArray(EVENTS_FILE)
Dash -> Dash : build summary rows
Dash --> Ctrl : List of OrganizerEventSummary
Ctrl --> Page : My Events table rows

Page --> Organizer : dashboard rendered
@enduml
```

## SD-03: Manage Events and Edit Event

```plantuml
@startuml
title SD-03 Manage Events and Edit Event

actor Organizer
participant "ManageEventsView" as Manage
participant "OrganizerEventController" as Ctrl
participant "EventService" as Svc
participant "EventRepository" as Repo
database "events.json" as JSON
participant "SceneManager" as Scenes
participant "EditEventPage" as Edit

Organizer -> Manage : open Manage Events
Manage -> Ctrl : getManagedEvents()
Ctrl -> Svc : getEventsByOrganizer(organizerId)
Svc -> Repo : findEventsByOrganizer(organizerId)
Repo -> JSON : read events
Repo -> Repo : filter by organizerId
Repo --> Svc : organizer events
Svc --> Ctrl : organizer events
Ctrl --> Manage : event table rows

Organizer -> Manage : click Edit
Manage -> Ctrl : prepareEdit(eventId)
Ctrl -> Svc : getEventById(eventId)
Svc -> Repo : findById(eventId)
Repo -> JSON : read events
JSON --> Repo : event row
Repo --> Svc : EventData
Svc --> Ctrl : EventData

Ctrl -> Ctrl : check owner = current organizer
Ctrl -> Scenes : showPage(EDIT_EVENT)
Scenes --> Edit : create EditEventPage

Edit -> Ctrl : getEditingEvent()
Ctrl --> Edit : EventData
Edit -> Edit : prefill fields and tier rows

Organizer -> Edit : change fields and save
Edit -> Ctrl : saveEdit(..., TierDraft list)
Ctrl -> Ctrl : parse venue, date, time, tiers
Ctrl -> Svc : updateEvent(organizer, eventId, ..., TierUpdate list)
Svc -> Svc : validate owner, status, dates, capacity, sold tiers
Svc -> Repo : updateEvent(updated EventData)

Repo -> JSON : lock and read events
Repo -> Repo : find row, check owner and venue overlap\npreserve bookings/id/status/createdAt\nreplace venue and tiers
Repo -> JSON : atomic write
JSON --> Repo : saved
Repo --> Svc : updated

Svc -> Repo : findById(eventId)
Repo --> Svc : fresh EventData
Svc --> Ctrl : updated EventData
Ctrl --> Edit : success
Edit --> Organizer : "Event updated successfully."
@enduml
```

## ST-01: Event Lifecycle

```plantuml
@startuml
title ST-01 Event Lifecycle

[*] --> DRAFT : new Event()
DRAFT --> PUBLISHED : publish()
PUBLISHED --> COMPLETED : complete()
DRAFT --> CANCELLED : cancel()
PUBLISHED --> CANCELLED : cancel()
COMPLETED --> [*]
CANCELLED --> [*]
@enduml
```

## ST-02: Booking Lifecycle

```plantuml
@startuml
title ST-02 Booking Lifecycle

[*] --> PENDING : create Booking and reserve tickets
PENDING --> CONFIRMED : payment completes or free checkout
PENDING --> CANCELLED : payment fails or attendee cancels
PENDING --> EXPIRED : reservation timeout
CONFIRMED --> CANCELLED : Booking.cancel()
CONFIRMED --> [*]
CANCELLED --> [*]
EXPIRED --> [*]
@enduml
```

## ST-03: Ticket Lifecycle

```plantuml
@startuml
title ST-03 Ticket Lifecycle

[*] --> VALID : issued by Booking.issueTickets()
VALID --> USED : organizer checkInTicket()
VALID --> CANCELLED : booking cancel or expire
USED --> [*]
CANCELLED --> [*]
@enduml
```

## Mapping Between Design and Code

| Design element | Diagram | Actual code implementation |
|---|---|---|
| Organizer Home shows own published upcoming events | SD-01 | `HomeController.isOrganizer()`, `HomeController.publishedUpcomingEvents()`, `HomePage` |
| Published/upcoming event filter | SD-01 | `HomeController`: filter `startDateTime > now` and `organizerId == current organizer` |
| Organizer opens event details | SD-01 | `HomeController.openEventDetails()`, `EventController.openEventDetailsFrom()`, `SceneManager.showPage(Page.EVENT_DETAILS)` |
| Organizer event details are read-only | SD-01 | `EventDetailsView`: `organizerView = hasRole(EVENT_ORGANIZER)`; hides Save and Book controls |
| Organizer Dashboard statistics | SD-02 | `OrganizerDashboardController`, `OrganizerDashboardPage`, `DashboardService.getOrganizerStatistics()` |
| Dashboard event summaries/table | SD-02 | `DashboardService.getOrganizerEventSummariesFromStorage()`, records `OrganizerStatistics` and `OrganizerEventSummary` |
| Dashboard reads JSON data | SD-02 | `DashboardService.readArray(EVENTS_FILE)` reading `src/main/resources/data/events.json` |
| Manage Events list | SD-03 | `OrganizerEventController.getManagedEvents()`, `EventService.getEventsByOrganizer()`, `EventRepository.findEventsByOrganizer()`, `ManageEventsView` |
| Edit event ownership check | SD-03 | `OrganizerEventController.prepareEdit()`, `EventService.updateEvent()`, `EventRepository.updateEvent()` |
| Edit event form/prefill/save | SD-03 | `EditEventPage`, `OrganizerEventController.saveEdit()`, `EventService.TierUpdate` |
| Edit validation | SD-03 | `EventService.updateEvent()`: owner, `DRAFT`/`PUBLISHED` status, future start, end after start, capacity, duplicate tier names, sold-tier protection |
| Preserve booking/ticket links after edit | SD-03 | `EventRepository.updateEvent()` updates the existing JSON row and preserves `bookings`, event `id`, `status`, `createdAt`, and existing tier IDs |
| Atomic JSON edit | SD-03 | `EventRepository.update(Consumer<JsonArray>)`: lock file, read, modify, atomic write |
| Organizer navigation and role access | SD-01/SD-02/SD-03 | `Page`, `UserSession.canAccess()`, `SceneManager.showPage()`, `Main` page registrations, `NavigationBar` |
| Ticket check-in | Covered by ST-03 and mapping | `CheckInController.checkIn()`, `EventService.checkInTicket()`, `EventRepository.checkInTicket()` |
| Event states | ST-01 | `Event.java`: `DRAFT` constructor state, `publish()`, `cancel()`, `complete()`; edit guard in `EventService.updateEvent()` |
| Booking states | ST-02 | `Booking.java`: `PENDING` constructor state, `confirm()`, `cancel()`, `expire()`; orchestrated by `CheckoutService` |
| Ticket states | ST-03 | `Ticket.java`: `VALID` constructor state, `markUsed()`, `cancel()`; organizer check-in updates persisted JSON ticket status to `USED` in `EventRepository.checkInTicket()` |
| Saved Events page removed | Mapping only | Removed `Page.SAVED_EVENTS`, removed `SavedEventsView`, `NavigationBar` has no Saved Events button, `Main` no longer registers it |
| Saved-event storage remains for Itinerary | Mapping only | `EventRepository.saveEvent/removeSavedEvent/findSavedEventIds`, `EventController.getSavedEvents()` checks `Page.ITINERARY`, data in `saved_events.json` |
| Verification | Tests | `OrganizerManagementTest` validates edit preservation, ownership rejection, sold-tier protection, and check-in once |
