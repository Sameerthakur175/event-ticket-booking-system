import React, { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './style.css'


// Convert API date to local date and time

function localDateTime(iso) {

    const date = new Date(iso)

    return new Date(
        date - date.getTimezoneOffset() * 60000
    ).toISOString().slice(0, 16)
}


// Format date for displaying events

function formatDate(iso) {

    return new Date(iso).toLocaleString('en-IN', {
        day: 'numeric',
        month: 'short',
        year: 'numeric',
        hour: 'numeric',
        minute: '2-digit'
    })
}


// Format ticket price

function formatPrice(amount) {

    return '₹' + amount.toLocaleString('en-IN')
}


// Read form values

function getValues(form) {

    return Object.fromEntries(new FormData(form))
}


function App() {

    const [user, setUser] = useState(
        JSON.parse(sessionStorage.getItem('user'))
    )

    const [register, setRegister] = useState(false)

    const [page, setPage] = useState('Events')

    const [rows, setRows] = useState([])

    const [edit, setEdit] = useState(null)

    const [message, setMessage] = useState('')

    const [busy, setBusy] = useState(false)

    const [now, setNow] = useState(Date.now)

    const isAdmin = user?.role === 'ADMIN'


    // Update current time to disable started events

    useEffect(() => {

        const timer = setInterval(() => {
            setNow(Date.now())
        }, 1000)

        return () => clearInterval(timer)

    }, [])


    // Logout

    function logout() {

        sessionStorage.removeItem('user')

        setUser(null)
        setRows([])
        setEdit(null)
        setPage('Events')
        setRegister(false)
        setMessage('')
    }


    // Common function for backend API requests

    async function api(path, method = 'GET', data) {

        const headers = {}

        if (user) {

            headers.Authorization =
                'Bearer ' + user.token
        }

        if (data) {

            headers['Content-Type'] =
                'application/json'
        }

        const response = await fetch('/api' + path, {

            method: method,
            headers: headers,
            body: JSON.stringify(data)
        })

        const result = await response.json()
            .catch(() => null)

        if (response.status === 401 && user) {

            logout()

            throw new Error(
                'Session expired. Please log in again.'
            )
        }

        if (!response.ok) {

            const validationErrors = Object.values(
                result?.errors || {}
            ).join(', ')

            throw new Error(

                validationErrors ||

                result?.message ||

                'Request failed (' +
                response.status + ')'
            )
        }

        return result
    }


    // Handle loading and error messages

    async function run(task) {

        setBusy(true)
        setMessage('')

        try {

            await task()

        } catch (error) {

            setMessage(error.message)

        } finally {

            setBusy(false)
        }
    }


    // Load events or current user's bookings

    async function load(nextPage, query = '') {

        const path = nextPage === 'Events'

            ? '/events' + query

            : '/bookings/me'

        const result = await api(path)

        setRows(result)
        setPage(nextPage)
        setEdit(null)
    }


    // Load upcoming events after login

    useEffect(() => {

        if (user) {

            run(() => load('Events'))
        }

    }, [user])


    // Login and registration

    function handleLogin(event) {

        event.preventDefault()

        const data = getValues(event.currentTarget)

        run(async () => {

            const action = register
                ? 'register'
                : 'login'

            const account = await api(
                '/auth/' + action,
                'POST',
                data
            )

            sessionStorage.setItem(
                'user',
                JSON.stringify(account)
            )

            setUser(account)
        })
    }


    // Search and filter events

    function handleSearch(event) {

        event.preventDefault()

        const params = new URLSearchParams()

        const formData = new FormData(
            event.currentTarget
        )

        for (const [key, value] of formData) {

            if (value) {

                if (key.endsWith('Date')) {

                    params.set(
                        key,
                        new Date(value).toISOString()
                    )

                } else {

                    params.set(key, value)
                }
            }
        }

        run(() => load(
            'Events',
            '/search?' + params.toString()
        ))
    }


    // Send booking and admin requests

    function change(path, method, data, notice) {

        run(async () => {

            await api(path, method, data)

            setEdit(null)

            try {

                await load(page)

                document.getElementById('search')
                    ?.reset()

            } catch {

                throw new Error(
                    notice +
                    ' Refresh to see the latest list.'
                )
            }

            setMessage(notice)
        })
    }


    // Create and update an event

    function saveEvent(event) {

        event.preventDefault()

        const data = getValues(event.currentTarget)

        data.dateTime = new Date(
            data.dateTime
        ).toISOString()

        data.ticketPrice = Number(
            data.ticketPrice
        )

        if (edit.id) {

            change(
                '/events/' + edit.id,
                'PUT',
                data,
                'Event updated successfully.'
            )

        } else {

            data.seatsAvailable = Number(
                data.seatsAvailable
            )

            change(
                '/events',
                'POST',
                data,
                'Event created successfully.'
            )
        }
    }


    // Display success or error messages

    const feedback = (

        <p
            role="status"
            className="my-3 text-orange-900"
        >
            {message}
        </p>
    )


    // LOGIN AND REGISTER PAGE

    if (!user) {

        return (

            <main className="mx-auto mt-24 max-w-sm p-5">

                <h1 className="text-4xl mb-2">
                    Box Office
                </h1>

                <p className="text-sm text-stone-500">

                    {register
                        ? 'Create your account'
                        : 'Sign in to book tickets'}

                </p>

                <form
                    onSubmit={handleLogin}
                    className="my-6 grid gap-4"
                >

                    <label>

                        Email

                        <input
                            type="email"
                            name="email"
                            placeholder="Enter your email"
                            required
                        />

                    </label>

                    <label>

                        Password

                        <input
                            type="password"
                            name="password"
                            placeholder="Enter your password"
                            minLength={8}
                            required
                        />

                    </label>

                    <button
                        className="primary"
                        disabled={busy}
                    >

                        {busy
                            ? 'Please wait...'
                            : register
                                ? 'Register'
                                : 'Log in'}

                    </button>

                </form>

                <button
                    disabled={busy}
                    onClick={() => {

                        setRegister(!register)
                        setMessage('')

                    }}
                >

                    {register
                        ? 'Already registered? Log in'
                        : 'Create an account'}

                </button>

                {feedback}

            </main>
        )
    }


    // MAIN DASHBOARD

    return (

        <main className="mx-auto max-w-5xl p-5">

            <fieldset
                disabled={busy}
                className="min-w-0"
            >

                {/* Navigation bar */}

                <header
                    className="flex flex-wrap items-center
                    gap-2 border-b border-stone-300 pb-4"
                >

                    <strong
                        className="mr-auto font-serif text-2xl"
                    >
                        Box Office
                    </strong>

                    {['Events', 'My bookings'].map(tab => (

                        <button
                            key={tab}
                            className={
                                page === tab
                                    ? 'text-green-900 underline'
                                    : ''
                            }
                            onClick={() =>
                                run(() => load(tab))
                            }
                        >
                            {tab}
                        </button>

                    ))}

                    <button onClick={logout}>
                        Log out
                    </button>

                </header>


                <div
                    className="mt-3 text-sm text-stone-500"
                >

                    {user.email}

                    {isAdmin && ' · Admin'}

                </div>


                {feedback}


                {/* Page heading */}

                <div
                    className="my-6 flex items-center
                    justify-between"
                >

                    <h1 className="text-3xl">

                        {edit
                            ? edit.id
                                ? 'Edit event'
                                : 'Add event'
                            : page}

                    </h1>

                    {isAdmin &&
                        page === 'Events' &&
                        !edit && (

                        <button
                            className="primary"
                            onClick={() => setEdit({})}
                        >
                            Add event
                        </button>

                    )}

                </div>


                {/* ADMIN EVENT FORM */}

                {edit ? (

                    <form
                        onSubmit={saveEvent}
                        className="grid gap-4 sm:grid-cols-2"
                    >

                        <label>

                            Event code

                            <input
                                name="eventCode"
                                defaultValue={edit.eventCode}
                                required
                            />

                        </label>


                        <label>

                            Event name

                            <input
                                name="name"
                                defaultValue={edit.name}
                                required
                            />

                        </label>


                        <label>

                            Venue

                            <input
                                name="venue"
                                defaultValue={edit.venue}
                                required
                            />

                        </label>


                        <label>

                            Category

                            <input
                                name="category"
                                placeholder="Concert, Sports, Theatre"
                                defaultValue={edit.category}
                                required
                            />

                        </label>


                        <label>

                            Date and time

                            <input
                                type="datetime-local"
                                name="dateTime"

                                defaultValue={
                                    edit.id
                                        ? localDateTime(
                                            edit.dateTime
                                        )
                                        : ''
                                }

                                required
                            />

                        </label>


                        <label>

                            Ticket price (₹)

                            <input
                                type="number"
                                name="ticketPrice"
                                min="0"
                                step="0.01"
                                defaultValue={edit.ticketPrice}
                                required
                            />

                        </label>


                        {!edit.id && (

                            <label>

                                Available seats

                                <input
                                    type="number"
                                    name="seatsAvailable"
                                    min="0"
                                    step="1"
                                    required
                                />

                            </label>

                        )}


                        <div
                            className="flex gap-3
                            sm:col-span-2"
                        >

                            <button className="primary">

                                {edit.id
                                    ? 'Update event'
                                    : 'Save event'}

                            </button>

                            <button
                                type="button"
                                onClick={() => setEdit(null)}
                            >
                                Cancel
                            </button>

                        </div>

                    </form>

                ) : (

                    <>

                        {/* SEARCH AND FILTERS */}

                        {page === 'Events' && (

                            <form
                                id="search"
                                onSubmit={handleSearch}
                                className="mb-6 grid gap-3
                                sm:grid-cols-3"
                            >

                                <input
                                    name="name"
                                    placeholder="Search events"
                                    aria-label="Event name"
                                />

                                <input
                                    name="venue"
                                    placeholder="Venue"
                                    aria-label="Venue"
                                />

                                <input
                                    name="category"
                                    placeholder="Category"
                                    aria-label="Category"
                                />


                                <label>

                                    From

                                    <input
                                        type="datetime-local"
                                        name="startDate"
                                    />

                                </label>


                                <label>

                                    Until

                                    <input
                                        type="datetime-local"
                                        name="endDate"
                                    />

                                </label>


                                <div
                                    className="flex
                                    items-end gap-2"
                                >

                                    <input
                                        name="minPrice"
                                        type="number"
                                        min="0"
                                        step="0.01"
                                        placeholder="Min ₹"
                                        aria-label="Minimum price"
                                    />

                                    <input
                                        name="maxPrice"
                                        type="number"
                                        min="0"
                                        step="0.01"
                                        placeholder="Max ₹"
                                        aria-label="Maximum price"
                                    />

                                </div>


                                <div className="flex gap-2">

                                    <button className="primary">
                                        Search
                                    </button>

                                    <button
                                        type="reset"
                                        onClick={() =>
                                            run(() =>
                                                load('Events')
                                            )
                                        }
                                    >
                                        Clear
                                    </button>

                                </div>

                            </form>

                        )}


                        {busy && (

                            <p className="text-stone-500">
                                Loading...
                            </p>

                        )}


                        {!busy && rows.length === 0 && (

                            <p className="text-stone-500 py-6">

                                {page === 'Events'
                                    ? 'No events found.'
                                    : 'You have no bookings yet.'}

                            </p>

                        )}


                        {/* EVENTS AND BOOKINGS LIST */}

                        {rows.map(row => {

                            const booked =
                                page === 'My bookings'

                            const eventTime = booked
                                ? row.eventDate
                                : row.dateTime

                            const started =
                                Date.parse(eventTime) <= now

                            const path =
                                '/events/' + row.id

                            return (

                                <article

                                    key={
                                        row.bookingId ?? row.id
                                    }

                                    className="flex flex-wrap
                                    items-center justify-between
                                    gap-4 border-t
                                    border-stone-300 py-5"
                                >

                                    <div>

                                        <p
                                            className="text-sm
                                            text-green-900"
                                        >

                                            {formatDate(eventTime)}

                                        </p>


                                        <h2 className="text-2xl">

                                            {row.eventName ??
                                                row.name}

                                        </h2>


                                        <p className="text-stone-600">

                                            {row.venue}

                                            {' · '}

                                            {booked
                                                ? row.status
                                                : row.category}

                                        </p>


                                        <p className="font-medium">

                                            {booked

                                                ? row.tickets +
                                                  ' tickets · ' +
                                                  formatPrice(
                                                      row.totalPrice
                                                  )

                                                : formatPrice(
                                                      row.ticketPrice
                                                  ) +
                                                  ' · ' +
                                                  row.seatsAvailable +
                                                  ' seats left'
                                            }

                                        </p>


                                        {booked && (

                                            <p
                                                className="text-xs
                                                text-stone-500"
                                            >

                                                Booking ID:
                                                {' '}
                                                {row.bookingId}

                                            </p>

                                        )}

                                    </div>


                                    {/* CANCEL BOOKING */}

                                    {booked ? (

                                        row.status === 'CONFIRMED'
                                        && !started && (

                                            <button

                                                className="text-red-700"

                                                onClick={() => {

                                                    if (confirm(
                                                        'Cancel this booking?'
                                                    )) {

                                                        change(

                                                            '/bookings/' +
                                                            row.bookingId +
                                                            '/cancel',

                                                            'POST',

                                                            undefined,

                                                            'Booking cancelled.'
                                                        )
                                                    }
                                                }}
                                            >

                                                Cancel booking

                                            </button>

                                        )

                                    ) : (

                                        <div>

                                            {/* BOOK TICKETS */}

                                            <form

                                                className="flex gap-2"

                                                onSubmit={event => {

                                                    event.preventDefault()

                                                    const form =
                                                        getValues(
                                                            event.currentTarget
                                                        )

                                                    change(

                                                        path + '/book',

                                                        'POST',

                                                        {
                                                            tickets:
                                                                Number(
                                                                    form.qty
                                                                )
                                                        },

                                                        'Tickets booked successfully.'
                                                    )
                                                }}
                                            >

                                                <input

                                                    className="max-w-20"

                                                    aria-label="Tickets"

                                                    type="number"

                                                    name="qty"

                                                    min="1"

                                                    step="1"

                                                    max={
                                                        row.seatsAvailable
                                                    }

                                                    defaultValue="1"

                                                    required

                                                />


                                                <button

                                                    className="primary"

                                                    disabled={
                                                        started ||
                                                        row.seatsAvailable <= 0
                                                    }
                                                >

                                                    {started

                                                        ? 'Started'

                                                        : row.seatsAvailable > 0

                                                            ? 'Book'

                                                            : 'Sold out'
                                                    }

                                                </button>

                                            </form>


                                            {/* ADMIN ACTIONS */}

                                            {isAdmin && (

                                                <div
                                                    className="mt-2 flex
                                                    flex-wrap"
                                                >

                                                    <button

                                                        onClick={() => {

                                                            setEdit(row)

                                                            window.scrollTo(
                                                                0, 0
                                                            )
                                                        }}
                                                    >

                                                        Edit

                                                    </button>


                                                    <button

                                                        onClick={() => {

                                                            const input = prompt(
                                                                'How many seats to add?'
                                                            )

                                                            if (input === null) {
                                                                return
                                                            }

                                                            const seats =
                                                                Number(input)

                                                            if (
                                                                !Number.isInteger(
                                                                    seats
                                                                ) ||
                                                                seats < 1
                                                            ) {

                                                                setMessage(
                                                                    'Enter a positive whole number.'
                                                                )

                                                                return
                                                            }

                                                            change(

                                                                path +
                                                                '/add-seats',

                                                                'POST',

                                                                { seats },

                                                                'Seats added successfully.'
                                                            )
                                                        }}
                                                    >

                                                        Add seats

                                                    </button>


                                                    <button

                                                        className="text-red-700"

                                                        onClick={() => {

                                                            if (confirm(
                                                                'Delete ' +
                                                                row.name +
                                                                '?'
                                                            )) {

                                                                change(

                                                                    path,

                                                                    'DELETE',

                                                                    undefined,

                                                                    'Event deleted.'
                                                                )
                                                            }
                                                        }}
                                                    >

                                                        Delete

                                                    </button>

                                                </div>

                                            )}

                                        </div>

                                    )}

                                </article>
                            )
                        })}

                    </>

                )}

            </fieldset>

        </main>
    )
}


createRoot(
    document.getElementById('root')
).render(<App />)