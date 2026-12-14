import React from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth'
import { ProtectedRoute, ThemeProvider } from './components'
import { AccountPage, AdminRoute, BookingPage, HomePage, LoginPage, MovieDetailPage, MoviesPage, TheatresPage, TicketPage } from './pages'
import './style.css'

function App() {
  return <ThemeProvider><AuthProvider><BrowserRouter><Routes>
    <Route path="/" element={<HomePage />} />
    <Route path="/movies" element={<MoviesPage />} />
    <Route path="/movies/:id" element={<MovieDetailPage />} />
    <Route path="/theatres" element={<TheatresPage />} />
    <Route path="/book/:id" element={<BookingPage />} />
    <Route path="/login" element={<LoginPage />} />
    <Route path="/account" element={<ProtectedRoute><AccountPage /></ProtectedRoute>} />
    <Route path="/ticket/:id" element={<ProtectedRoute><TicketPage /></ProtectedRoute>} />
    <Route path="/admin" element={<AdminRoute />} />
    <Route path="*" element={<HomePage />} />
  </Routes></BrowserRouter></AuthProvider></ThemeProvider>
}

createRoot(document.getElementById('root')).render(<React.StrictMode><App /></React.StrictMode>)
