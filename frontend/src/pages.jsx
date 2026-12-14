import { lazy, Suspense, useEffect, useMemo, useState } from 'react'
import { Link, useLocation, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { api, formatDate, getErrorMessage, money, unwrapList } from './api'
import { useAuth } from './auth'
import { EmptyState, Field, Icon, Loading, MovieGrid, Notice, PageIntro, PageShell, ProtectedRoute, SelectField } from './components'
import { normalizeSeats } from './seats'

const SeatCanvas = lazy(() => import('./SeatCanvas'))

function useRemote(load, deps = []) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    load().then((result) => { if (active) setData(result) }).catch((failure) => { if (active) setError(getErrorMessage(failure)) }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  // The caller controls the dependencies; `load` is intentionally refreshed on each requested fetch.
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)
  return { data, error, loading, setData, setError, setLoading }
}

function useGenres() {
  return useRemote(async () => unwrapList((await api.get('/api/genres')).data), [])
}

export function HomePage() {
  const now = useRemote(async () => unwrapList((await api.get('/api/movies/now-showing')).data), [])
  const upcoming = useRemote(async () => unwrapList((await api.get('/api/movies/upcoming')).data), [])
  const featured = now.data?.[0]
  const featuredId = featured?.id ?? featured?.movieId
  const featuredGenres = (featured?.genres || []).map((genre) => genre.name).filter(Boolean).join(' · ')
  const featuredPoster = featured?.posterUrl || featured?.posterURL || featured?.poster || featured?.imageUrl
  return <PageShell>
    <section className="hero-wrap premiere-hero"><div className="hero-content">
      <div className="hero-copy"><span className="eyebrow"><span className="live-dot" /> TONIGHT'S FEATURE</span><h1>{featured?.title || 'Find your next film.'}</h1><div className="feature-meta"><span>{featuredGenres || featured?.genre?.name || featured?.genre || 'Premiere pick'}</span><span>{featured?.language || 'Language TBA'}</span><span>{featured?.rating || featured?.certification || 'Rating pending'}</span></div><p>{featured?.description || featured?.synopsis || 'Choose a film, find your cinema, and settle in for the show.'}</p><div className="hero-actions"><Link className="button button-primary" to={featuredId ? `/movies/${featuredId}` : '/movies?tab=now'}>Book tickets <Icon name="arrow" /></Link><Link className="text-link" to="/movies">Browse all films <Icon name="arrow" size={16} /></Link></div></div>
      <Link className="featured-poster" to={featuredId ? `/movies/${featuredId}` : '/movies?tab=now'} aria-label={featured?.title ? `View ${featured.title}` : 'Browse movies'}>
        {featuredPoster ? <img src={featuredPoster} alt={`${featured?.title || 'Featured movie'} poster`} /> : <div className="featured-poster-placeholder"><span>THE FEATURE</span><strong>{featured?.title || 'Premiere Night'}</strong></div>}
        <span className="poster-caption">{featured?.title || 'Now showing'}</span>
      </Link>
    </div><div className="hero-bottom"><span><Icon name="ticket" size={16} /> THE LIGHTS ARE ABOUT TO DIM</span><Link to="/theatres">Find a theatre <Icon name="arrow" size={14} /></Link></div></section>
    <section className="content-section"><div className="section-heading"><div><span className="eyebrow">ON THE BIG SCREEN</span><h2>Now showing<span className="brand-period">.</span></h2></div><Link className="text-link" to="/movies?tab=now">All now showing <Icon name="arrow" size={16} /></Link></div>{now.loading ? <Loading label="Finding showtimes…" /> : now.error ? <Notice>{now.error} <Link to="/movies?tab=now">Browse all movies</Link></Notice> : <MovieGrid movies={now.data || []} />}</section>
    <section className="upcoming-band"><div className="content-section upcoming-inner"><div className="section-heading"><div><span className="eyebrow">COMING TO A CINEMA NEAR YOU</span><h2>On the horizon<span className="brand-period">.</span></h2></div><Link className="text-link" to="/movies?tab=upcoming">See what's next <Icon name="arrow" size={16} /></Link></div>{upcoming.loading ? <Loading label="Looking ahead…" /> : upcoming.error ? <Notice>{upcoming.error}</Notice> : <MovieGrid movies={upcoming.data || []} emptyTitle="Nothing announced yet" />}</div></section>
  </PageShell>
}

export function MoviesPage() {
  const [searchParams] = useSearchParams()
  const [filters, setFilters] = useState({ q: '', genre: '', language: '', status: searchParams.get('tab') === 'upcoming' ? 'UPCOMING' : searchParams.get('tab') === 'now' ? 'NOW_SHOWING' : '' })
  const [query, setQuery] = useState(filters)
  const genres = useGenres()
  const movies = useRemote(async () => {
    const params = Object.fromEntries(Object.entries(query).filter(([, value]) => value))
    if (params.status) {
      params.availability = params.status === 'NOW_SHOWING' ? 'now-showing' : 'upcoming'
      delete params.status
    }
    return unwrapList((await api.get('/api/movies', { params })).data)
  }, [query.q, query.genre, query.language, query.status])
  const update = (key, value) => setFilters((previous) => ({ ...previous, [key]: value }))
  const submit = (event) => { event.preventDefault(); setQuery(filters) }
  return <PageShell><div className="page-container">
    <PageIntro eyebrow="THE MOVIE GUIDE" title="Find your film." copy="From the next big premiere to a hidden gem. Your next movie night starts here." />
    <form className="filter-bar" onSubmit={submit}><label className="search-field"><Icon name="search" /><input value={filters.q} onChange={(event) => update('q', event.target.value)} placeholder="Search movies…" aria-label="Search movies" /></label>
      <SelectField label="Genre" value={filters.genre} onChange={(event) => update('genre', event.target.value)}><option value="">All genres</option>{(genres.data || []).map((genre) => <option key={genre.id ?? genre.name} value={genre.name || genre.id}>{genre.name}</option>)}</SelectField>
      <SelectField label="Language" value={filters.language} onChange={(event) => update('language', event.target.value)}><option value="">Any language</option>{['English', 'Hindi', 'Tamil', 'Telugu', 'Kannada', 'Malayalam'].map((language) => <option key={language}>{language}</option>)}</SelectField>
      <SelectField label="Showing" value={filters.status} onChange={(event) => update('status', event.target.value)}><option value="">All movies</option><option value="NOW_SHOWING">Now showing</option><option value="UPCOMING">Coming soon</option></SelectField>
      <button className="button button-primary" type="submit">Search <Icon name="search" size={16} /></button></form>
    {genres.error && <Notice>{genres.error} Genre filters may be unavailable.</Notice>}
    {movies.loading ? <Loading label="Finding your next film…" /> : movies.error ? <Notice>{movies.error}</Notice> : <><div className="results-label">{movies.data?.length || 0} MOVIES</div><MovieGrid movies={movies.data || []} /></>}
  </div></PageShell>
}

export function MovieDetailPage() {
  const { id } = useParams()
  const [city, setCity] = useState('')
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10))
  const movie = useRemote(async () => {
    const { data } = await api.get(`/api/movies/${id}`)
    return data?.movie || data
  }, [id])
  const shows = useRemote(async () => unwrapList((await api.get('/api/shows', { params: { movieId: id, ...(city ? { theatreId: city } : {}), date } })).data), [id, city, date])
  const theatres = useRemote(async () => unwrapList((await api.get('/api/theatres')).data), [])
  const result = movie.data || {}
  if (movie.loading) return <PageShell><div className="page-container"><Loading label="Loading movie…" /></div></PageShell>
  if (movie.error) return <PageShell><div className="page-container"><Notice>{movie.error}</Notice></div></PageShell>
  const poster = result.posterUrl || result.posterURL || result.poster || result.imageUrl
  const title = result.title || result.name || 'Movie details'
  return <PageShell><div className="page-container">
    <Link className="back-link" to="/movies"><Icon name="back" size={16} /> All movies</Link>
    <section className="movie-detail"><div className="detail-poster">{poster ? <img src={poster} alt={`${title} poster`} /> : <div className="poster-placeholder"><Icon name="film" size={34} /><span>Poster unavailable</span></div>}</div><div className="detail-copy"><span className="eyebrow">{result.status || 'FEATURE PRESENTATION'}</span><h1>{title}</h1><div className="movie-meta">{[...(result.genres || []).map((genre) => genre.name), result.language, result.certification, result.durationMinutes ? `${result.durationMinutes} min` : null, result.releaseDate ? formatDate(result.releaseDate, { year: 'numeric' }) : null].filter(Boolean).map((tag) => <span key={tag}>{tag}</span>)}</div><p>{result.description || result.synopsis || 'Movie details have not been provided.'}</p><div className="detail-actions"><a className="button button-quiet" href="#showtimes"><Icon name="clock" /> Find showtimes</a>{result.trailerUrl && <a className="button button-quiet" href={result.trailerUrl} target="_blank" rel="noreferrer">Watch trailer <Icon name="arrow" size={15} /></a>}</div></div></section>
    <section className="showtimes-section" id="showtimes"><div className="section-heading"><div><span className="eyebrow">PICK YOUR SCREEN</span><h2>Showtimes<span className="brand-period">.</span></h2></div></div>
      <div className="showtime-filters"><SelectField label="Cinema" value={city} onChange={(event) => setCity(event.target.value)}><option value="">All cinemas</option>{(theatres.data || []).map((theatre) => <option key={theatre.id ?? theatre.theatreId} value={theatre.id ?? theatre.theatreId}>{theatre.name || theatre.theatreName}</option>)}</SelectField><Field label="Date" type="date" value={date} onChange={(event) => setDate(event.target.value)} /></div>
      {theatres.error && <Notice>{theatres.error}</Notice>}
      {shows.loading ? <Loading label="Checking showtimes…" /> : shows.error ? <Notice>{shows.error}</Notice> : shows.data?.length ? <div className="showtime-list">{shows.data.map((show, index) => <article className="showtime-card" key={show.id ?? show.showId ?? index}><div className="showtime-info"><strong>{show.theatreName || show.theatre?.name || 'Cinema'}</strong><span>{show.screenName || show.screen?.name || 'Screen'} · {result.language || 'Standard'}</span></div><div className="showtime-time"><Icon name="clock" size={16} />{formatDate(show.startsAt || show.startTime || show.showTime, { hour: 'numeric', minute: '2-digit' })}</div><div className="showtime-price">{money(show.regularPrice ?? show.ticketPrice ?? show.price, show.currency || 'INR') || 'View seats'}</div><Link className="button button-primary button-small" to={`/book/${show.id ?? show.showId}`} state={{ movie: result, show }}>Choose seats <Icon name="arrow" size={15} /></Link></article>)}</div> : <EmptyState title="No showtimes for this date">Try another date or check back later.</EmptyState>}
    </section>
  </div></PageShell>
}

export function TheatresPage() {
  const [city, setCity] = useState('')
  const theatres = useRemote(async () => unwrapList((await api.get('/api/theatres', { params: city ? { city } : {} })).data), [city])
  const [active, setActive] = useState(null)
  const screens = useRemote(async () => active ? unwrapList((await api.get(`/api/theatres/${active}/screens`)).data) : [], [active])
  const [screenId, setScreenId] = useState(null)
  const seats = useRemote(async () => screenId ? normalizeSeats((await api.get(`/api/screens/${screenId}/seats`)).data, 'available') : [], [screenId])
  return <PageShell><div className="page-container"><PageIntro eyebrow="YOUR LOCAL CINEMA" title="Find a theatre." copy="Search for a cinema and explore its screens and seating." />
    <form className="theatre-search" onSubmit={(event) => { event.preventDefault(); setCity(event.currentTarget.city.value.trim()) }}><Icon name="pin" /><input name="city" defaultValue={city} placeholder="Enter a city" aria-label="City" /><button className="button button-primary">Search</button></form>
    {theatres.loading ? <Loading label="Finding cinemas…" /> : theatres.error ? <Notice>{theatres.error}</Notice> : !theatres.data?.length ? <EmptyState title="No theatres found">Try another city or search again later.</EmptyState> : <div className="theatre-layout"><div className="theatre-list">{theatres.data.map((theatre) => { const id = theatre.id ?? theatre.theatreId; return <button className={`theatre-item ${active === id ? 'theatre-active' : ''}`} onClick={() => { setActive(id); setScreenId(null) }} key={id}><span className="theatre-pin"><Icon name="pin" /></span><span><strong>{theatre.name || theatre.theatreName}</strong><small>{[theatre.city, theatre.address].filter(Boolean).join(' · ') || 'Address unavailable'}</small></span><Icon name="arrow" size={16} /></button> })}</div>
    <div className="theatre-panel">{!active ? <EmptyState title="Select a cinema">Choose a theatre to see its screens.</EmptyState> : screens.loading ? <Loading label="Loading screens…" /> : screens.error ? <Notice>{screens.error}</Notice> : !screens.data?.length ? <EmptyState title="No screens listed">Screen information is not available for this cinema.</EmptyState> : <><span className="eyebrow">SCREENS</span><div className="screen-pills">{screens.data.map((screen) => { const id = screen.id ?? screen.screenId; return <button key={id} className={`screen-pill ${screenId === id ? 'active' : ''}`} onClick={() => setScreenId(id)}>{screen.name || screen.screenName || `Screen ${id}`}</button> })}</div>{screenId && <>{seats.loading ? <Loading label="Loading layout…" /> : seats.error ? <Notice>{seats.error}</Notice> : <SeatSummary seats={seats.data || []} />}</>}</>}</div></div>}
  </div></PageShell>
}

function SeatSummary({ seats }) {
  return <div className="screen-seat-summary"><div className="screen-mini">SCREEN</div><div className="mini-seats">{seats.map((seat) => <span key={seat.id ?? seat.label} title={`${seat.label} · ${seat.category || 'seat'}`} className="mini-seat mini-available" />)}</div><p>{seats.length} seats · Physical seating layout</p></div>
}

export function BookingPage() {
  const { id: showId } = useParams()
  const { user } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const show = location.state?.show || null
  const movie = location.state?.movie || null
  const seatsState = useRemote(async () => normalizeSeats((await api.get(`/api/shows/${showId}/seats`)).data), [showId])
  const [selectedIds, setSelectedIds] = useState(() => new Set(
    Array.isArray(location.state?.selectedSeatIds) ? location.state.selectedSeatIds.map(String) : [],
  ))
  const [resetKey, setResetKey] = useState(0)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [payment, setPayment] = useState(null)
  const selected = useMemo(() => (seatsState.data || []).filter((seat) => selectedIds.has(String(seat.id))), [seatsState.data, selectedIds])
  useEffect(() => {
    if (seatsState.loading || !seatsState.data) return
    const availableIds = new Set(seatsState.data
      .filter((seat) => seat.status === 'available')
      .map((seat) => String(seat.id)))
    setSelectedIds((previous) => {
      const current = new Set([...previous].filter((seatId) => availableIds.has(seatId)))
      return current.size === previous.size ? previous : current
    })
  }, [seatsState.data, seatsState.loading])
  const total = selected.reduce((sum, seat) => sum + Number(seat.price ?? seat.ticketPrice ?? show?.regularPrice ?? show?.ticketPrice ?? show?.price ?? 0), 0)
  const hasPrices = selected.length > 0 && selected.every((seat) => {
    const price = seat.price ?? seat.ticketPrice ?? show?.regularPrice ?? show?.ticketPrice ?? show?.price
    return price !== undefined && price !== null && price !== '' && Number.isFinite(Number(price))
  })
  const toggleSeat = (seat) => setSelectedIds((previous) => {
    const next = new Set(previous)
    if (next.has(String(seat.id))) next.delete(String(seat.id))
    else next.add(String(seat.id))
    return next
  })

  const book = async () => {
    if (!selected.length) return
    if (!user) {
      navigate('/login', {
        state: {
          from: `/book/${showId}`,
          selectedSeatIds: selected.map((seat) => String(seat.id)),
          movie,
          show,
        },
      })
      return
    }
    setBusy(true); setError('')
    let activeLockId
    let bookingCreated = false
    try {
      const lockResponse = await api.post('/api/bookings/lock-seats', { showId, seatIds: selected.map((seat) => seat.id) })
      const lock = lockResponse.data
      const lockId = lock?.lockId ?? lock?.id ?? lock?.lock?.id
      if (!lockId) throw new Error('The seat lock response did not include a lock ID. Please try again.')
      activeLockId = lockId
      const lockedSeatIds = new Set(selected.map((seat) => String(seat.id)))
      seatsState.setData((seatsState.data || []).map((seat) => lockedSeatIds.has(String(seat.id)) ? { ...seat, status: 'locked' } : seat))
      setSelectedIds(new Set())
      const bookingResponse = await api.post('/api/bookings', { showId, lockId, seatIds: selected.map((seat) => seat.id) })
      const booking = bookingResponse.data?.booking || bookingResponse.data
      const bookingId = booking?.id ?? booking?.bookingId
      if (!bookingId) throw new Error('The booking response did not include a booking ID.')
      bookingCreated = true
      setPayment({ bookingId, needsInitiation: true })
      const initiatedPayment = await initiatePayment(bookingId)
      if (initiatedPayment.provider === 'MOCK' && !initiatedPayment.redirectUrl && !initiatedPayment.checkoutUrl) {
        await verifyPayment(initiatedPayment)
      }
    } catch (failure) {
      if (activeLockId && !bookingCreated) {
        try { await api.delete(`/api/bookings/locks/${activeLockId}`) }
        catch (cleanupFailure) { setError(`${getErrorMessage(failure)} The temporary seat hold could not be released and will expire automatically.`) }
      }
      try {
        const refreshed = normalizeSeats((await api.get(`/api/shows/${showId}/seats`)).data)
        seatsState.setData(refreshed)
        setSelectedIds((previous) => new Set([...previous].filter((seatId) => refreshed.some((seat) => String(seat.id) === seatId && seat.status === 'available'))))
      } catch (refreshFailure) {
        setError((current) => current || `${getErrorMessage(failure)} Seat availability could not be refreshed.`)
      }
      setError((current) => current || (failure.response ? getErrorMessage(failure) : failure.message || getErrorMessage(failure)))
    }
    finally { setBusy(false) }
  }

  const initiatePayment = async (bookingId) => {
    const { data } = await api.post('/api/payments/initiate', { bookingId })
    const initiatedPayment = { ...data, bookingId, needsInitiation: false }
    setPayment(initiatedPayment)
    if (data?.redirectUrl || data?.checkoutUrl) window.location.assign(data.redirectUrl || data.checkoutUrl)
    return initiatedPayment
  }

  const verifyPayment = async (paymentToVerify = payment) => {
    if (!paymentToVerify?.bookingId) return
    setBusy(true); setError('')
    try {
      const { data } = await api.post('/api/payments/verify', { paymentId: paymentToVerify.paymentId ?? paymentToVerify.id })
      if (data?.verified === false || !['SUCCEEDED'].includes(String(data?.status || '').toUpperCase())) {
        const status = String(data?.status || '').toUpperCase()
        if (status === 'FAILED') {
          setPayment((current) => ({ ...current, failed: true }))
          seatsState.setData(normalizeSeats((await api.get(`/api/shows/${showId}/seats`)).data))
        }
        throw new Error(status === 'FAILED' ? 'Payment failed. Your seat hold will expire automatically.' : 'Payment has not been confirmed yet.')
      }
      const verified = data?.bookingId ?? paymentToVerify.bookingId
      navigate(`/ticket/${verified}`, { state: { verified: true, payment: data } })
    } catch (failure) { setError(getErrorMessage(failure)) }
    finally { setBusy(false) }
  }

  const continuePayment = async () => {
    if (!payment?.needsInitiation) return verifyPayment()
    setBusy(true); setError('')
    try { await initiatePayment(payment.bookingId) }
    catch (failure) { setError(getErrorMessage(failure)) }
    finally { setBusy(false) }
  }

  return <PageShell><div className="page-container booking-container"><Link className="back-link" to={movie ? `/movies/${movie.id ?? movie.movieId}` : '/movies'}><Icon name="back" size={16} /> Back to movie</Link>
    <PageIntro eyebrow="MAKE IT A MOVIE NIGHT" title="Pick your seats." copy={`${movie?.title || movie?.name || show?.movieTitle || 'Choose a seat'}${show?.theatreName ? ` · ${show.theatreName}` : ''}${show?.startsAt ? ` · ${formatDate(show.startsAt, { hour: 'numeric', minute: '2-digit' })}` : ''}`} />
    {seatsState.loading ? <Loading label="Loading live seat availability…" /> : seatsState.error ? <Notice>{seatsState.error}</Notice> : !seatsState.data?.length ? <EmptyState title="Seat layout unavailable">This showing has no seats available to display.</EmptyState> : <>
      <div className="seat-toolbar"><span>3D SEAT MAP <i>·</i> DRAG TO ROTATE, SCROLL TO ZOOM</span><button className="reset-button" onClick={() => setResetKey((current) => current + 1)}><Icon name="rotate" size={15} /> Reset view</button></div>
      <Suspense fallback={<Loading label="Preparing the interactive seat map…" />}><SeatCanvas seats={seatsState.data} selectedIds={selectedIds} onToggle={toggleSeat} resetKey={resetKey} /></Suspense>
      <div className="seat-legend">{[['available','Available'],['selected','Selected'],['premium','Premium'],['locked','Locked'],['booked','Booked']].map(([key,label]) => <span key={key}><i className={`legend-dot legend-${key}`} />{label}</span>)}</div>
      <div className="booking-bottom"><div><span className="selection-count">{selected.length} <span>{selected.length === 1 ? 'seat' : 'seats'} selected</span></span>{selected.length > 0 && <span className="selection-seats">{selected.map((seat) => seat.label).join(', ')}</span>}<span className="selection-price">{selected.length ? hasPrices ? money(total, show?.currency || 'INR') : 'Price at confirmation' : 'Choose your seats'}</span></div><button className="button button-primary" disabled={!selected.length || busy} onClick={book}>{busy ? 'Booking…' : user ? 'Book selected seats' : 'Sign in to book'} <Icon name="arrow" size={16} /></button></div>
      {error && <Notice>{error}</Notice>}
      {payment && <div className="payment-panel"><div><span className="eyebrow">{payment.failed ? 'PAYMENT FAILED' : 'BOOKING CREATED'}</span><h3>{payment.failed ? 'Your booking was not confirmed.' : 'One last step.'}</h3><p>{payment.failed ? 'The temporary seat hold has been released. Select seats again to retry.' : `Complete payment to confirm your tickets. Booking reference: ${payment.bookingId}`}</p></div>{payment.failed ? <Link className="button button-primary" to={movie ? `/movies/${movie.id ?? movie.movieId}` : '/movies'}>Choose seats again <Icon name="arrow" size={16} /></Link> : <button className="button button-primary" disabled={busy} onClick={continuePayment}>{busy ? 'Please wait…' : payment.needsInitiation ? 'Start payment' : 'Verify payment'} <Icon name="check" size={16} /></button>}</div>}
    </>}
  </div></PageShell>
}

export function LoginPage() {
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({ fullName: '', email: '', password: '', phoneNumber: '' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const { saveUser } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [searchParams] = useSearchParams()
  const onChange = (event) => setForm((previous) => ({ ...previous, [event.target.name]: event.target.value }))
  const submit = async (event) => {
    event.preventDefault(); setBusy(true); setError('')
    try {
      if (mode === 'register') {
        await api.post('/api/auth/register', { fullName: form.fullName, email: form.email, password: form.password, phoneNumber: form.phoneNumber })
      }
      const { data } = await api.post('/api/auth/login', { email: form.email, password: form.password })
      if (!data?.accessToken) throw new Error('The login response did not include an access token.')
      localStorage.setItem('reelhouse-token', data.accessToken)
      const account = data.user
      const next = account || (await api.get('/api/users/me')).data
      saveUser(next?.user || next)
      const returnState = location.state?.selectedSeatIds ? {
        selectedSeatIds: location.state.selectedSeatIds,
        movie: location.state.movie,
        show: location.state.show,
      } : undefined
      navigate(searchParams.get('redirect') || location.state?.from || '/', { replace: true, state: returnState })
    } catch (failure) { setError(failure.response ? getErrorMessage(failure) : failure.message) }
    finally { setBusy(false) }
  }
  return <PageShell><div className="auth-page"><div className="auth-art"><span className="eyebrow">YOUR NEXT MOVIE NIGHT</span><h2>All the drama.<br /><em>None of the hassle.</em></h2><p>One account. Every cinema. The best seats in the house.</p><div className="auth-art-orbit"><Icon name="ticket" size={35} /></div><span className="auth-art-caption">CURTAIN UP. WORLD OFF.</span></div>
    <div className="auth-card"><span className="eyebrow">{mode === 'login' ? 'WELCOME BACK' : 'JOIN THE CLUB'}</span><h1>{mode === 'login' ? 'Sign in.' : 'Create account.'}</h1><p>{mode === 'login' ? 'Your seat is almost ready.' : 'Great movies are better shared.'}</p>
      {error && <Notice>{error}</Notice>}
      <form className="auth-form" onSubmit={submit}>{mode === 'register' && <><Field label="Full name" name="fullName" autoComplete="name" required value={form.fullName} onChange={onChange} /><Field label="Phone number" name="phoneNumber" type="tel" autoComplete="tel" required value={form.phoneNumber} onChange={onChange} /></>}<Field label="Email address" name="email" type="email" autoComplete="email" required value={form.email} onChange={onChange} /><Field label="Password" name="password" type="password" autoComplete={mode === 'login' ? 'current-password' : 'new-password'} minLength="8" required value={form.password} onChange={onChange} /><button className="button button-primary auth-submit" disabled={busy}>{busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'} <Icon name="arrow" size={16} /></button></form>
      <div className="auth-switch">{mode === 'login' ? 'New to Reelhouse?' : 'Already have an account?'} <button onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError('') }}>{mode === 'login' ? 'Create account' : 'Sign in'}</button></div>
    </div>
  </div></PageShell>
}

export function AccountPage() {
  const { user, saveUser, signOut } = useAuth()
  const [profile, setProfile] = useState({ fullName: user?.fullName || '', email: user?.email || '', phoneNumber: user?.phoneNumber || '', profileImageUrl: user?.profileImageUrl || '' })
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const bookings = useRemote(async () => unwrapList((await api.get('/api/users/me/bookings')).data), [])
  const submit = async (event) => {
    event.preventDefault(); setBusy(true); setError(''); setMessage('')
    try {
      const { data } = await api.put('/api/users/me', profile)
      const updated = data?.user || data
      saveUser(updated)
      setProfile({ fullName: updated.fullName || '', email: updated.email || '', phoneNumber: updated.phoneNumber || '', profileImageUrl: updated.profileImageUrl || '' })
      setMessage('Your profile has been updated.')
    } catch (failure) { setError(getErrorMessage(failure)) }
    finally { setBusy(false) }
  }
  return <PageShell><div className="page-container"><PageIntro eyebrow="YOUR REELHOUSE ACCOUNT" title={`Hello, ${user?.fullName?.split(' ')[0] || 'movie lover'}.`} copy="Your details, your tickets, your next great night." />
    <div className="account-grid"><section className="account-panel"><div className="panel-title"><span className="avatar avatar-large">{profile.profileImageUrl ? <img src={profile.profileImageUrl} alt="" /> : (user?.fullName || user?.email || 'U')[0].toUpperCase()}</span><div><h2>Your details</h2><p>Account status: {user?.status || 'ACTIVE'}</p></div></div>{message && <Notice kind="success">{message}</Notice>}{error && <Notice>{error}</Notice>}<form className="account-form" onSubmit={submit}><Field label="Full name" value={profile.fullName} onChange={(event) => setProfile({ ...profile, fullName: event.target.value })} required /><Field label="Email address" type="email" value={profile.email} onChange={(event) => setProfile({ ...profile, email: event.target.value })} required /><Field label="Phone number" type="tel" value={profile.phoneNumber || ''} onChange={(event) => setProfile({ ...profile, phoneNumber: event.target.value })} /><Field label="Profile image URL" type="url" value={profile.profileImageUrl || ''} onChange={(event) => setProfile({ ...profile, profileImageUrl: event.target.value })} /><button className="button button-primary" disabled={busy}>{busy ? 'Saving…' : 'Save changes'}</button></form><button className="text-button sign-out-wide" onClick={signOut}>Sign out</button></section>
    <section className="account-panel"><div className="panel-title"><span className="account-panel-icon"><Icon name="ticket" /></span><div><h2>Your bookings</h2><p>Past nights and upcoming plans.</p></div></div>{bookings.loading ? <Loading /> : bookings.error ? <Notice>{bookings.error}</Notice> : bookings.data?.length ? <div className="booking-list">{bookings.data.map((booking, index) => { const id = booking.bookingId ?? booking.id; const status = booking.bookingStatus || booking.status; const isTicketAvailable = status === 'CONFIRMED' && booking.ticketStatus === 'ISSUED'; const content = <><span><strong>{booking.movieName || booking.movieTitle || `Booking ${id}`}</strong><small>{formatDate(booking.showDateTime || booking.showTime)} · {booking.theatreName || 'Theatre'} · {booking.seatCount ?? 0} seats · {status || 'Status unavailable'}{booking.amount != null ? ` · ${money(booking.amount, booking.currency || 'INR')}` : ''}</small></span>{isTicketAvailable && <Icon name="arrow" size={17} />}</>; return isTicketAvailable ? <Link className="booking-row" to={`/ticket/${id}`} key={id ?? index}>{content}</Link> : <div className="booking-row" key={id ?? index}>{content}</div> })}</div> : <EmptyState title="No bookings yet">Your next great night out is just around the corner.</EmptyState>}</section></div>
  </div></PageShell>
}

export function TicketPage() {
  const { id } = useParams()
  const ticket = useRemote(async () => (await api.get(`/api/tickets/${id}`)).data, [id])
  const data = ticket.data?.ticket || ticket.data
  const qr = useRemote(async () => {
    if (data?.status !== 'ISSUED') return null
    const response = await api.get(`/api/tickets/${id}/qr`, { responseType: 'blob' })
    return URL.createObjectURL(response.data)
  }, [id, data?.status])
  const [downloadError, setDownloadError] = useState('')
  useEffect(() => () => { if (qr.data) URL.revokeObjectURL(qr.data) }, [qr.data])
  const downloadTicket = async () => {
    setDownloadError('')
    try {
      const response = await api.get(`/api/tickets/${id}/download`, { responseType: 'blob' })
      const url = URL.createObjectURL(response.data)
      const link = document.createElement('a')
      link.href = url
      link.download = 'movie-ticket.pdf'
      link.click()
      window.setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (failure) {
      setDownloadError(getErrorMessage(failure))
    }
  }
  if (ticket.loading) return <PageShell><div className="page-container"><Loading label="Retrieving your ticket…" /></div></PageShell>
  if (ticket.error) return <PageShell><div className="page-container"><Notice>{ticket.error}</Notice></div></PageShell>
  return <PageShell><div className="ticket-page"><span className="eyebrow">{data.status === 'ISSUED' ? 'YOUR MOVIE NIGHT IS CONFIRMED' : `TICKET STATUS: ${data.status}`}</span><div className="ticket-card"><div className="ticket-main"><span className="ticket-check"><Icon name="check" size={25} /></span><span className="eyebrow">BOOKING CONFIRMATION</span><h1>{data.movieName || data.movieTitle || data.movie?.title || 'Your ticket'}</h1><p>Keep this ticket handy. The previews are almost over.</p><div className="ticket-details"><div><span>BOOKING REFERENCE</span><strong>{data.bookingReference || data.bookingId || data.id || id}</strong></div><div><span>DATE & TIME</span><strong>{formatDate(data.showDateTime || data.showTime || data.show?.startsAt || data.dateTime)}</strong></div><div><span>CINEMA</span><strong>{data.theatreName || data.theatre?.name || 'See booking details'}{data.screenName ? ` · ${data.screenName}` : ''}</strong></div><div><span>SEATS</span><strong>{(data.seats || data.seatLabels || []).map((seat) => typeof seat === 'string' ? seat : seat.label || seat.seatNumber).join(', ') || 'See booking details'}</strong></div><div><span>TOTAL</span><strong>{money(data.amount, data.currency || 'INR') || '—'}</strong></div></div>{downloadError && <Notice>{downloadError}</Notice>}<div className="ticket-actions"><button className="button button-quiet" onClick={downloadTicket} disabled={data.status !== 'ISSUED'}>Download PDF</button><Link className="button button-quiet" to="/account">Back to your account</Link></div></div><div className="ticket-side"><span className="ticket-cut ticket-cut-top" />{qr.loading ? <Loading label="Preparing QR…" /> : qr.error ? <Notice>{qr.error}</Notice> : qr.data ? <img className="ticket-qr" src={qr.data} alt="Ticket validation QR code" /> : <span className="ticket-void">Ticket not valid</span>}<small>REELHOUSE · ADMIT ONE</small><span className="ticket-cut ticket-cut-bottom" /></div></div></div></PageShell>
}

const adminTypes = [
  { key: 'movies', label: 'Movies', fields: [['title','Title'],['description','Description','textarea'],['durationMinutes','Duration (min)','number'],['language','Language'],['releaseDate','Release date','date'],['certification','Certification'],['posterUrl','Poster URL'],['trailerUrl','Trailer URL'],['status','Status','select',['DRAFT','PUBLISHED','ARCHIVED']],['genreIds','Genre IDs (comma-separated)']] },
  { key: 'genres', label: 'Genres', fields: [['name','Name']] },
  { key: 'theatres', label: 'Theatres', fields: [['name','Name'],['city','City'],['address','Address'],['phoneNumber','Phone number'],['timeZone','Time zone'],['active','Active','select',['true','false']]] },
  { key: 'screens', label: 'Screens', parent: 'theatre', fields: [['name','Name'],['screenType','Screen type','select',['STANDARD','IMAX','THREE_D','FOUR_DX','OTHER']],['active','Active','select',['true','false']]] },
  { key: 'seats', label: 'Seats', parent: 'screen', fields: [['rowLabel','Row'],['seatNumber','Seat number','number'],['category','Category','select',['REGULAR','PREMIUM','RECLINER']],['active','Active','select',['true','false']]] },
  { key: 'shows', label: 'Shows', fields: [['movieId','Movie ID'],['screenId','Screen ID'],['startsAt','Starts at','datetime-local'],['endsAt','Ends at','datetime-local'],['regularPrice','Regular price','number'],['premiumPrice','Premium price','number'],['reclinerPrice','Recliner price','number'],['currency','Currency']] },
  { key: 'users', label: 'Accounts', fields: [] },
]

async function loadAdminItems(type, parentId, theatreId) {
  if (type === 'users') return unwrapList((await api.get('/api/admin/users')).data)
  if (type === 'screens') return parentId ? unwrapList((await api.get(`/api/theatres/${parentId}/screens`)).data) : []
  if (type === 'seats') return parentId ? unwrapList((await api.get(`/api/screens/${parentId}/seats`)).data) : []
  return unwrapList((await api.get(`/api/${type}`)).data)
}

function prepareAdminPayload(type, values) {
  const payload = { ...values }
  if (type === 'movies') {
    payload.durationMinutes = Number(payload.durationMinutes)
    payload.genreIds = String(payload.genreIds || '').split(',').map((id) => id.trim()).filter(Boolean)
  }
  if (type === 'theatres' || type === 'screens' || type === 'seats') {
    if (payload.active !== undefined) payload.active = payload.active === 'true'
  }
  if (type === 'seats') payload.seatNumber = Number(payload.seatNumber)
  if (type === 'shows') {
    for (const field of ['regularPrice', 'premiumPrice', 'reclinerPrice']) payload[field] = Number(payload[field])
    for (const field of ['startsAt', 'endsAt']) payload[field] = new Date(payload[field]).toISOString()
  }
  return payload
}

export function AdminPage() {
  const [type, setType] = useState('movies')
  const active = adminTypes.find((item) => item.key === type)
  const [theatreId, setTheatreId] = useState('')
  const [screenId, setScreenId] = useState('')
  const theatres = useRemote(async () => unwrapList((await api.get('/api/theatres')).data), [])
  const screens = useRemote(async () => theatreId ? unwrapList((await api.get(`/api/theatres/${theatreId}/screens`)).data) : [], [theatreId])
  const parentId = active.parent === 'theatre' ? theatreId : active.parent === 'screen' ? screenId : ''
  const items = useRemote(() => loadAdminItems(type, parentId, theatreId), [type, parentId])
  const dashboard = useRemote(async () => (await api.get('/api/admin/dashboard/stats')).data, [])
  const [form, setForm] = useState({})
  const [editing, setEditing] = useState(null)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const update = (key, value) => setForm((previous) => ({ ...previous, [key]: value }))
  const edit = (item) => {
    setEditing(item.id ?? item.userId)
    setForm(Object.fromEntries(active.fields.map(([key]) => {
      let value = item[key] ?? ''
      if (key === 'genreIds') value = (item.genres || []).map((genre) => genre.id).join(', ')
      if (key === 'startsAt' || key === 'endsAt') value = value ? new Date(value).toISOString().slice(0, 16) : ''
      if (key === 'active' && value !== '') value = String(value)
      return [key, value]
    })))
    setError(''); setMessage('')
  }
  const reset = () => { setEditing(null); setForm({}); setError(''); setMessage('') }
  const submit = async (event) => {
    event.preventDefault(); setBusy(true); setError(''); setMessage('')
    try {
      const payload = prepareAdminPayload(type, form)
      if (type === 'screens') {
        if (editing !== null) await api.put(`/api/screens/${editing}`, payload)
        else await api.post(`/api/theatres/${theatreId}/screens`, payload)
      } else if (type === 'seats') {
        if (editing !== null) await api.put(`/api/seats/${editing}`, payload)
        else await api.post(`/api/screens/${screenId}/seats`, payload)
      } else if (editing !== null) await api.put(`/api/${type}/${editing}`, payload)
      else await api.post(`/api/${type}`, payload)
      setMessage(`${active.label.slice(0, -1)} ${editing !== null ? 'updated' : 'created'}.`)
      reset(); items.setData(await loadAdminItems(type, parentId, theatreId))
    } catch (failure) { setError(getErrorMessage(failure)) }
    finally { setBusy(false) }
  }
  const remove = async (item) => {
    const id = item.id ?? item.userId
    setBusy(true); setError(''); setMessage('')
    try {
      if (type === 'users') {
        const status = String(item.status || '').toUpperCase() === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
        await api.patch(`/api/admin/users/${id}/status`, { status })
      } else if (type === 'screens') await api.delete(`/api/screens/${id}`)
      else if (type === 'seats') await api.delete(`/api/seats/${id}`)
      else await api.delete(`/api/${type}/${id}`)
      setMessage(type === 'users' ? 'Account status updated.' : `${active.label.slice(0, -1)} removed.`)
      items.setData(await loadAdminItems(type, parentId, theatreId))
    } catch (failure) { setError(getErrorMessage(failure)) }
    finally { setBusy(false) }
  }
  return <PageShell><div className="page-container admin-container"><PageIntro eyebrow="CONTROL ROOM" title="Cinema management." copy="Manage the movies, venues, schedules, and accounts behind the show." />
    {dashboard.error && <Notice>{dashboard.error}</Notice>}
    {dashboard.data && <div className="admin-stats">{[['Users',dashboard.data.totalUsers],['Movies',dashboard.data.totalMovies],['Theatres',dashboard.data.totalTheatres],['Shows',dashboard.data.totalShows],['Bookings',dashboard.data.totalBookings],['Revenue',money(dashboard.data.revenue, dashboard.data.currency) || dashboard.data.revenue]].map(([label,value]) => <div className="admin-stat" key={label}><span>{label}</span><strong>{value ?? 0}</strong></div>)}</div>}
    <div className="admin-tabs">{adminTypes.map((item) => <button key={item.key} className={item.key === type ? 'active' : ''} onClick={() => { setType(item.key); reset() }}>{item.label}</button>)}</div>
    {message && <Notice kind="success">{message}</Notice>}{error && <Notice>{error}</Notice>}
    <div className="admin-layout"><section className="admin-panel"><div className="admin-panel-heading"><div><span className="eyebrow">CATALOGUE</span><h2>{active.label}</h2></div><span className="admin-count">{items.data?.length || 0}</span></div>
      {active.parent === 'theatre' && <SelectField label="Theatre" value={theatreId} onChange={(event) => { setTheatreId(event.target.value); setScreenId(''); reset() }}><option value="">Select a theatre</option>{(theatres.data || []).map((item) => <option value={item.id} key={item.id}>{item.name}</option>)}</SelectField>}
      {active.parent === 'screen' && <><SelectField label="Theatre" value={theatreId} onChange={(event) => { setTheatreId(event.target.value); setScreenId(''); reset() }}><option value="">Select a theatre</option>{(theatres.data || []).map((item) => <option value={item.id} key={item.id}>{item.name}</option>)}</SelectField><SelectField label="Screen" value={screenId} onChange={(event) => { setScreenId(event.target.value); reset() }}><option value="">Select a screen</option>{(screens.data || []).map((item) => <option value={item.id} key={item.id}>{item.name}</option>)}</SelectField></>}
      {items.loading ? <Loading /> : items.error ? <Notice>{items.error}</Notice> : items.data?.length ? <div className="admin-list">{items.data.map((item, index) => { const id = item.id ?? item.userId; return <div className="admin-row" key={id ?? index}><span><strong>{item.title || item.name || item.fullName || item.email || item.label || `Record ${id}`}</strong><small>{item.city || item.status || item.email || item.category || item.screenType || (id ? `ID ${id}` : 'Details unavailable')}</small></span>{type !== 'users' && <button onClick={() => edit(item)}>Edit</button>}<button className="admin-danger" disabled={busy} onClick={() => remove(item)}>{type === 'users' ? 'Toggle status' : 'Delete'}</button></div> })}</div> : <EmptyState title={`No ${active.label.toLowerCase()} yet`}>{type === 'users' ? 'Registered accounts will appear here.' : 'Create the first record using the form.'}</EmptyState>}</section>
    {type !== 'users' && <section className="admin-panel admin-form-panel"><div className="admin-panel-heading"><div><span className="eyebrow">{editing !== null ? 'UPDATE RECORD' : 'ADD TO THE LINEUP'}</span><h2>{editing !== null ? 'Edit' : 'New'} {active.label.slice(0, -1).toLowerCase()}</h2></div>{editing !== null && <button className="reset-button" onClick={reset}>Cancel</button>}</div>
      <form className="admin-form" onSubmit={submit}>{active.fields.map(([key, label, kind, options]) => kind === 'select' ? <SelectField key={key} label={label} value={form[key] ?? (key === 'status' ? 'PUBLISHED' : key === 'screenType' ? 'STANDARD' : key === 'category' ? 'REGULAR' : key === 'currency' ? 'INR' : '')} onChange={(event) => update(key, event.target.value)} required={['status','screenType','category','active'].includes(key)}><option value="">Select…</option>{options.map((option) => <option key={option} value={option}>{option}</option>)}</SelectField> : kind === 'textarea' ? <label className="field" key={key}><span>{label}</span><textarea value={form[key] || ''} onChange={(event) => update(key, event.target.value)} /></label> : <Field key={key} label={label} type={kind || 'text'} step={kind === 'number' ? 'any' : undefined} value={form[key] ?? ''} onChange={(event) => update(key, event.target.value)} required={['title','name','city','address','timeZone','rowLabel','seatNumber','movieId','screenId','startsAt','endsAt','regularPrice','premiumPrice','reclinerPrice','currency'].includes(key)} />)}<button className="button button-primary" disabled={busy || ((type === 'screens' || type === 'seats') && !parentId)}>{busy ? 'Saving…' : editing !== null ? 'Save changes' : 'Create record'} <Icon name="arrow" size={16} /></button></form></section>}</div>
  </div></PageShell>
}

export function AdminRoute() {
  return <ProtectedRoute admin><AdminPage /></ProtectedRoute>
}
