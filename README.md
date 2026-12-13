# Event Ticket Booking System

A full-stack web application where users can browse upcoming
events, book tickets and manage their bookings.

The application also provides an admin interface for creating
events, updating event details and managing seat availability.

This project was developed as part of the Incubyte assessment.

## Tech Stack

| Layer | Technology |
|-------|------------|
| Backend | Java 17, Spring Boot |
| Frontend | React, Tailwind CSS, Vite |
| Database | MySQL |
| Authentication | Spring Security, JWT |
| ORM | Spring Data JPA, Hibernate |
| Testing | JUnit 5, Mockito |
| Build Tool | Maven |

## Features

### User

- Register and log in
- Browse upcoming events
- Search events by name, venue and category
- Filter events by date and ticket price
- Book multiple tickets
- View booking history
- Cancel eligible bookings

### Admin

- Create new events
- Update existing events
- Delete events without booking history
- Add seats to existing events

## Business Rules

- Each event has a unique event code.
- Users must book at least one ticket.
- Ticket quantities must be whole numbers.
- Users cannot book more tickets than the available seats.
- Users cannot book events that have already started.
- The booking price is calculated using the ticket price
  at the time of booking.
- Only the booking owner can cancel a booking.
- A booking cannot be cancelled twice.
- Cancelled tickets are returned to the available seats.

## Project Structure

```text
ticketbooking/
├── src/
│   ├── main/
│   │   ├── java/
│   │   └── resources/
│   └── test/
├── frontend/
├── screenshots/
├── prompts/
├── test-reports/
├── pom.xml
└── README.md
```

## Prerequisites

Ensure the following are installed on your system.

- Java 17
- MySQL 8 or later
- Node.js 22 or a compatible newer version
- npm
- Maven or the included Maven wrapper

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/Sameerthakur175/event-ticket-booking-system.git
cd event-ticket-booking-system
```

### 2. Create the MySQL database

Open MySQL Workbench and execute the following query.

```sql
CREATE DATABASE IF NOT EXISTS ticket_booking_db;
```

Hibernate creates the required tables when the application
starts.

### 3. Configure environment variables

Configure the following environment variables in your IDE
or terminal.

```text
DB_USERNAME=your_mysql_username
DB_PASSWORD=your_mysql_password
JWT_SECRET=your_base64_encoded_jwt_secret
ADMIN_EMAIL=admin@example.com
ADMIN_PASSWORD=your_admin_password
```

An example configuration is available in `.env.example`.

Generate a JWT secret using OpenSSL.

```bash
openssl rand -base64 32
```

In IntelliJ IDEA, environment variables can be configured
under Run → Edit Configurations → Environment variables.

The admin account is created during the initial application
startup using the configured admin credentials.

### 4. Run the backend

For Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

For Linux or macOS:

```bash
./mvnw spring-boot:run
```

Alternatively, run `TicketbookingApplication.java`
directly from IntelliJ IDEA.

The backend runs at:

http://localhost:8080

### 5. Run the frontend

Open a separate terminal.

```bash
cd frontend
npm ci
npm run dev
```

Open the following URL in your browser.

http://localhost:5173

## API Endpoints

### Authentication

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/auth/register | Register a user |
| POST | /api/auth/login | Log in |

### Events

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/events | Create an event |
| GET | /api/events | Get upcoming events |
| GET | /api/events/search | Search and filter events |
| PUT | /api/events/{id} | Update an event |
| DELETE | /api/events/{id} | Delete an event |
| POST | /api/events/{id}/add-seats | Add seats |

### Bookings

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/events/{id}/book | Book tickets |
| GET | /api/bookings/me | View personal bookings |
| POST | /api/bookings/{id}/cancel | Cancel a booking |

Protected endpoints require a JWT bearer token.

```text
Authorization: Bearer <token>
```

## Booking Example

Request:

```http
POST /api/events/1/book
```

```json
{
  "tickets": 2
}
```

If an event has 100 available seats and a user books two
tickets, the available seat count becomes 98.

Cancelling the booking restores the seat count to 100.

## Database Design

The application uses three main tables.

| Table | Purpose |
|-------|---------|
| users | User accounts and roles |
| events | Event information and seat availability |
| bookings | Booking details and cancellation status |

Each booking is associated with one user and one event.

## Implementation Details

### Authentication

Passwords are hashed using BCrypt. JWT tokens are used to
authenticate requests to protected endpoints.

### Concurrent Bookings

The booking service uses transactions and pessimistic
database locking to prevent multiple users from booking
the same remaining seats simultaneously.

### Price Calculation

BigDecimal is used for ticket prices and booking totals.
The total price is stored when a booking is created so that
future ticket price changes do not affect existing bookings.

## Testing

JUnit 5 and Mockito are used to test booking business logic.

The test cases cover:

- Successful ticket booking
- Invalid ticket quantities
- Insufficient seat availability
- Booking past events
- Successful cancellation
- Duplicate cancellation
- Unauthorized cancellation
- Cancellation after an event starts

Run the tests using the Maven wrapper.

```powershell
.\mvnw.cmd test
```

The application context test requires the database and
environment variables to be configured.

## Application Screenshots

### Login

![Login](screenshots/login.png)

### Signup

![Registration](screenshots/signup.png)

### User Dashboard

![Dashboard](screenshots/userdashboard.png)

### Admin Dashboard

![Admin Dashboard](screenshots/admindashboard.png)

### Admin Create Event

![Create Event](screenshots/admincreateevent.png)


### My Bookings

![My Bookings](screenshots/mybooking.png)


## My AI Usage

### Tools Used

- OpenAI ChatGPT
- OpenAI Codex

### How AI Was Used

I used AI assistance throughout the development of this
project, including understanding the assessment requirements,
generating backend and frontend code and for creating the basic ideas for the testing

AI assistance contributed to:

- Spring Boot project structure and dependencies
- JWT authentication and Spring Security configuration
- Event management and ticket booking logic
- React frontend and backend integration
- JUnit and Mockito test cases

### Reflection

AI really helped me in this as it cleared my doubts of spring security version locking 
I think AI can be used to create the basic foundation of the project and then additional features can be added on top of it.

