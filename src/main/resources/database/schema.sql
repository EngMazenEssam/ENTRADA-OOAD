PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS users (
    id TEXT PRIMARY KEY,
    full_name TEXT NOT NULL CHECK (length(trim(full_name)) > 0),
    email TEXT NOT NULL UNIQUE CHECK (length(trim(email)) > 0),
    password_hash TEXT NOT NULL CHECK (length(trim(password_hash)) > 0),
    role TEXT NOT NULL CHECK (role IN ('ATTENDEE', 'EVENT_ORGANIZER', 'SYSTEM_ADMINISTRATOR')),
    account_status TEXT NOT NULL CHECK (account_status IN ('ACTIVE', 'SUSPENDED', 'DEACTIVATED')),
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS attendees (
    user_id TEXT PRIMARY KEY,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS organizers (
    user_id TEXT PRIMARY KEY,
    organization_name TEXT NOT NULL CHECK (length(trim(organization_name)) > 0),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS administrators (
    user_id TEXT PRIMARY KEY,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS venues (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
    address TEXT NOT NULL CHECK (length(trim(address)) > 0),
    capacity INTEGER NOT NULL CHECK (capacity > 0)
);

CREATE TABLE IF NOT EXISTS events (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL CHECK (length(trim(title)) > 0),
    description TEXT NOT NULL CHECK (length(trim(description)) > 0),
    category TEXT NOT NULL CHECK (category IN ('CONCERT', 'CONFERENCE', 'SPORTS', 'THEATER', 'FESTIVAL', 'WORKSHOP', 'OTHER')),
    start_datetime TEXT NOT NULL,
    end_datetime TEXT NOT NULL CHECK (end_datetime > start_datetime),
    organizer_id TEXT NOT NULL,
    venue_id TEXT NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('DRAFT', 'PUBLISHED', 'CANCELLED', 'COMPLETED')),
    created_at TEXT NOT NULL,
    FOREIGN KEY (organizer_id) REFERENCES organizers(user_id),
    FOREIGN KEY (venue_id) REFERENCES venues(id)
);

CREATE TABLE IF NOT EXISTS ticket_tiers (
    id TEXT PRIMARY KEY,
    event_id TEXT NOT NULL,
    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
    price TEXT NOT NULL CHECK (CAST(price AS NUMERIC) >= 0),
    total_quantity INTEGER NOT NULL CHECK (total_quantity > 0),
    available_quantity INTEGER NOT NULL CHECK (available_quantity >= 0 AND available_quantity <= total_quantity),
    UNIQUE (event_id, name),
    FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS bookings (
    id TEXT PRIMARY KEY,
    attendee_id TEXT NOT NULL,
    event_id TEXT NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'EXPIRED')),
    created_at TEXT NOT NULL,
    FOREIGN KEY (attendee_id) REFERENCES attendees(user_id),
    FOREIGN KEY (event_id) REFERENCES events(id)
);

CREATE TABLE IF NOT EXISTS tickets (
    id TEXT PRIMARY KEY,
    booking_id TEXT NOT NULL,
    ticket_tier_id TEXT NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('VALID', 'USED', 'CANCELLED')),
    issued_at TEXT NOT NULL,
    FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    FOREIGN KEY (ticket_tier_id) REFERENCES ticket_tiers(id)
);

CREATE TABLE IF NOT EXISTS payments (
    id TEXT PRIMARY KEY,
    booking_id TEXT NOT NULL,
    amount TEXT NOT NULL CHECK (CAST(amount AS NUMERIC) >= 0),
    payment_method TEXT NOT NULL CHECK (payment_method IN ('CARD', 'CASH', 'WALLET', 'BANK_TRANSFER')),
    status TEXT NOT NULL CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED', 'REFUNDED')),
    created_at TEXT NOT NULL,
    completed_at TEXT,
    FOREIGN KEY (booking_id) REFERENCES bookings(id)
);

CREATE TABLE IF NOT EXISTS refunds (
    id TEXT PRIMARY KEY,
    payment_id TEXT NOT NULL,
    amount TEXT NOT NULL CHECK (CAST(amount AS NUMERIC) >= 0),
    status TEXT NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'COMPLETED')),
    requested_at TEXT NOT NULL,
    completed_at TEXT,
    FOREIGN KEY (payment_id) REFERENCES payments(id)
);

CREATE TABLE IF NOT EXISTS itineraries (
    id TEXT PRIMARY KEY,
    attendee_id TEXT NOT NULL UNIQUE,
    FOREIGN KEY (attendee_id) REFERENCES attendees(user_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS saved_events (
    id TEXT PRIMARY KEY,
    attendee_id TEXT NOT NULL,
    event_id TEXT NOT NULL,
    saved_at TEXT NOT NULL,
    UNIQUE (attendee_id, event_id),
    FOREIGN KEY (attendee_id) REFERENCES attendees(user_id) ON DELETE CASCADE,
    FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE
);
-- Sample seed data for testing Explore Events & Event Details
INSERT OR IGNORE INTO users (id, full_name, email, password_hash, role, account_status, created_at)
VALUES ('11111111-1111-1111-1111-111111111111', 'Demo Organizer', 'org@entrada.com', 'hash123', 'EVENT_ORGANIZER', 'ACTIVE', '2026-12-01T10:00:00');

INSERT OR IGNORE INTO organizers (user_id, organization_name)
VALUES ('11111111-1111-1111-1111-111111111111', 'Cairo Events Co.');

INSERT OR IGNORE INTO venues (id, name, address, capacity)
VALUES ('22222222-2222-2222-2222-222222222221', 'Zewail City Hall A', '6th of October, Giza', 200);

INSERT OR IGNORE INTO venues (id, name, address, capacity)
VALUES ('22222222-2222-2222-2222-222222222222', 'Cairo Opera House', 'Zamalek, Cairo', 500);

INSERT OR IGNORE INTO venues (id, name, address, capacity)
VALUES ('22222222-2222-2222-2222-222222222223', 'Heliopolis Track', 'Heliopolis, Cairo', 300);

-- Event 1: FREE Workshop
INSERT OR IGNORE INTO events (id, title, description, category, start_datetime, end_datetime, organizer_id, venue_id, status, created_at)
VALUES ('33333333-3333-3333-3333-333333333331', 'Java OOP & JavaFX Workshop', 'Hands-on session covering MVC architecture, SQLite, and UI design.', 'WORKSHOP',
        '2026-12-22T10:00:00', '2026-12-22T13:00:00', '11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222221', 'PUBLISHED', '2026-12-01T10:00:00');

INSERT OR IGNORE INTO ticket_tiers (id, event_id, name, price, total_quantity, available_quantity)
VALUES ('44444444-4444-4444-4444-444444444441', '33333333-3333-3333-3333-333333333331', 'General Admission', '0.00', 100, 65);

-- Event 2: SELLING FAST Concert (20 / 100 left = 20%)
INSERT OR IGNORE INTO events (id, title, description, category, start_datetime, end_datetime, organizer_id, venue_id, status, created_at)
VALUES ('33333333-3333-3333-3333-333333333332', 'Cairo Jazz Night', 'An evening of live jazz performances in the heart of Zamalek.', 'CONCERT',
        '2026-12-28T20:00:00', '2026-12-28T23:00:00', '11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222', 'PUBLISHED', '2026-12-01T10:00:00');

INSERT OR IGNORE INTO ticket_tiers (id, event_id, name, price, total_quantity, available_quantity)
VALUES ('44444444-4444-4444-4444-444444444442', '33333333-3333-3333-3333-333333333332', 'Regular', '250.00', 60, 15);

INSERT OR IGNORE INTO ticket_tiers (id, event_id, name, price, total_quantity, available_quantity)
VALUES ('44444444-4444-4444-4444-444444444443', '33333333-3333-3333-3333-333333333332', 'VIP', '500.00', 40, 5);

-- Event 3: SOLD OUT Sports Event (0 / 150 left)
INSERT OR IGNORE INTO events (id, title, description, category, start_datetime, end_datetime, organizer_id, venue_id, status, created_at)
VALUES ('33333333-3333-3333-3333-333333333333', 'Cairo 10K Night Run', 'Annual community night run open to all fitness levels.', 'SPORTS',
        '2027-01-08T18:00:00', '2027-01-08T21:00:00', '11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222223', 'PUBLISHED', '2026-12-01T10:00:00');

INSERT OR IGNORE INTO ticket_tiers (id, event_id, name, price, total_quantity, available_quantity)
VALUES ('44444444-4444-4444-4444-444444444444', '33333333-3333-3333-3333-333333333333', 'Runner Pass', '150.00', 150, 0);