import React from 'react'
import { Link, NavLink } from 'react-router-dom'
import { useAuth } from './auth'

const ThemeContext = React.createContext(null)

export function ThemeProvider({ children }) {
  const [theme, setTheme] = React.useState(() => localStorage.getItem('reelhouse-theme') === 'light' ? 'light' : 'dark')

  React.useLayoutEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem('reelhouse-theme', theme)
  }, [theme])

  const toggleTheme = () => setTheme(current => current === 'dark' ? 'light' : 'dark')
  return <ThemeContext.Provider value={{ theme, toggleTheme }}>{children}</ThemeContext.Provider>
}

export function Icon({ name, size = 18, ...props }) {
  const paths = {
    film: <><rect x="3" y="4" width="18" height="16" rx="2" /><path d="M7 4v16M17 4v16M3 9h4m-4 6h4m10-6h4m-4 6h4" /></>,
    search: <><circle cx="11" cy="11" r="7" /><path d="m20 20-4-4" /></>,
    ticket: <><path d="M3 8a2 2 0 0 0 0 4v4a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-4a2 2 0 0 1 0-4V6a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2Z" /><path d="M13 5v2m0 4v2m0 4v2" /></>,
    user: <><circle cx="12" cy="8" r="4" /><path d="M5 21a7 7 0 0 1 14 0" /></>,
    pin: <><path d="M20 10c0 5-8 12-8 12S4 15 4 10a8 8 0 1 1 16 0Z" /><circle cx="12" cy="10" r="2" /></>,
    arrow: <><path d="M5 12h14m-7-7 7 7-7 7" /></>,
    back: <><path d="M19 12H5m7 7-7-7 7-7" /></>,
    close: <><path d="m18 6-12 12M6 6l12 12" /></>,
    menu: <><path d="M4 6h16M4 12h16M4 18h16" /></>,
    check: <path d="m5 12 4 4L19 6" />,
    clock: <><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></>,
    rotate: <><path d="M3 12a9 9 0 1 0 2.64-6.36L3 8" /><path d="M3 3v5h5" /></>,
    plus: <><path d="M12 5v14m-7-7h14" /></>,
    sun: <><circle cx="12" cy="12" r="4" /><path d="M12 2v2m0 16v2M4.93 4.93l1.42 1.42m11.3 11.3 1.42 1.42M2 12h2m16 0h2M4.93 19.07l1.42-1.42m11.3-11.3 1.42-1.42" /></>,
    moon: <path d="M20.9 13A9 9 0 0 1 11 3.1 9 9 0 1 0 20.9 13Z" />,
  }
  return <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" {...props}>{paths[name] || paths.film}</svg>
}

export function Header() {
  const { user, signOut } = useAuth()
  const { theme, toggleTheme } = React.useContext(ThemeContext)
  const [menuOpen, setMenuOpen] = React.useState(false)
  return (
    <header className="topbar">
      <div className="topbar-inner">
        <Link className="brand" to="/"><span className="brand-mark"><Icon name="film" size={20} /></span><span>reelhouse<span className="brand-period">.</span></span></Link>
        <button className="mobile-menu" onClick={() => setMenuOpen(!menuOpen)} aria-label="Toggle navigation"><Icon name="menu" /></button>
        <nav className={`main-nav ${menuOpen ? 'nav-open' : ''}`}>
          <NavLink to="/" end>Discover</NavLink>
          <NavLink to="/movies?tab=now">Now showing</NavLink>
          <NavLink to="/movies?tab=upcoming">Coming soon</NavLink>
          {['ADMIN', 'ROLE_ADMIN'].includes(user?.role) && <NavLink to="/admin">Manage</NavLink>}
        </nav>
        <div className="topbar-actions">
          <button className="theme-toggle" onClick={toggleTheme} aria-label={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`} aria-pressed={theme === 'light'}>
            <Icon name={theme === 'dark' ? 'sun' : 'moon'} size={17} />
            <span>{theme === 'dark' ? 'Light' : 'Dark'}</span>
          </button>
          {user ? <><Link className="avatar-link" to="/account"><span className="avatar">{(user.fullName || user.email || 'U')[0].toUpperCase()}</span><span className="account-name">{user.fullName?.split(' ')[0] || 'Account'}</span></Link><button className="sign-out" onClick={signOut}>Sign out</button></> : <Link className="button button-outline button-small" to="/login">Sign in <Icon name="arrow" size={15} /></Link>}
        </div>
      </div>
    </header>
  )
}

export function Footer() {
  return <footer className="footer"><Link className="brand" to="/"><span className="brand-mark"><Icon name="film" size={17} /></span><span>reelhouse<span className="brand-period">.</span></span></Link><span>Make tonight a movie night.</span><span>© {new Date().getFullYear()} Reelhouse</span></footer>
}

export function PageShell({ children }) {
  return <><Header /><main>{children}</main><Footer /></>
}

export function PageIntro({ eyebrow, title, copy, children }) {
  return <div className="page-intro"><div><span className="eyebrow">{eyebrow}</span><h1>{title}</h1>{copy && <p>{copy}</p>}</div>{children}</div>
}

export function Notice({ children, kind = 'error' }) {
  return <div className={`notice notice-${kind}`} role={kind === 'error' ? 'alert' : 'status'}>{children}</div>
}

export function Loading({ label = 'Loading…' }) {
  return <div className="loading" role="status"><span className="loading-skeleton" aria-hidden="true" /><span>{label}</span></div>
}

export function EmptyState({ title, children }) {
  return <div className="empty-state"><span className="empty-icon"><Icon name="film" size={24} /></span><h3>{title}</h3><p>{children}</p></div>
}

export function MovieCard({ movie }) {
  const id = movie.id ?? movie.movieId
  const title = movie.title || movie.name || 'Untitled movie'
  const poster = movie.posterUrl || movie.posterURL || movie.poster || movie.imageUrl
  const release = movie.releaseDate || movie.release_date
  return <Link className="movie-card" to={`/movies/${id}`}>
    <div className="poster-frame">{poster ? <img src={poster} alt={`${title} poster`} loading="lazy" /> : <div className="poster-placeholder"><Icon name="film" size={34} /><span>Poster unavailable</span></div>}<span className="poster-arrow"><Icon name="arrow" size={17} /></span></div>
    <div className="movie-card-copy"><div><h3>{title}</h3><span>{movie.genre?.name || movie.genre || movie.language || 'Feature film'}</span></div>{release && <span className="movie-release">{new Date(release).getFullYear()}</span>}</div>
  </Link>
}

export function MovieGrid({ movies, emptyTitle = 'No movies found' }) {
  if (!movies.length) return <EmptyState title={emptyTitle}>There are no matching movies available right now.</EmptyState>
  return <div className="movie-grid">{movies.map((movie, index) => <MovieCard key={movie.id ?? movie.movieId ?? index} movie={movie} />)}</div>
}

export function Field({ label, className = '', ...props }) {
  return <label className={`field ${className}`}><span>{label}</span><input {...props} /></label>
}

export function SelectField({ label, children, className = '', ...props }) {
  return <label className={`field ${className}`}><span>{label}</span><select {...props}>{children}</select></label>
}

export function ProtectedRoute({ children, admin = false }) {
  const { user } = useAuth()
  const location = useLocation()
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  if (admin && !['ADMIN', 'ROLE_ADMIN'].includes(user.role)) return <Navigate to="/" replace />
  return children
}

import { Navigate, useLocation } from 'react-router-dom'
