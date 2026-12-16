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
