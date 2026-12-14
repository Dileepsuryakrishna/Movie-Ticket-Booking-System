export function getSeatStatus(seat, defaultStatus = 'booked') {
  const status = String(seat.status || seat.seatStatus || (typeof seat.availability === 'string' ? seat.availability : '') || seat.state || '').toLowerCase()
  const available = seat.available ?? seat.isAvailable
  if ((available === false || seat.isBooked === true || seat.isLocked === true) && !status.includes('lock') && !status.includes('hold')) return seat.isLocked ? 'locked' : 'booked'
  if (available === true || status.includes('available') || status === 'free') return 'available'
  if (status.includes('lock') || status.includes('hold') || status.includes('reserved')) return 'locked'
  if (status.includes('book') || status.includes('sold') || seat.available === false) return 'booked'
  return defaultStatus
}

function makeLabel(seat, index) {
  const row = seat.rowLabel || seat.rowName || (typeof seat.row === 'string' ? seat.row : '')
  const number = seat.seatNumber ?? seat.number ?? seat.column ?? index + 1
  return seat.label || seat.seatLabel || `${row}${number}`
}

export function normalizeSeats(input, defaultStatus = 'booked') {
  let list = Array.isArray(input) ? input : input?.seats || input?.items || input?.content || input?.data || []
  if (list.seats) list = list.seats
  const rowLabels = [...new Set(list.map((seat) => String(seat.rowLabel ?? seat.rowName ?? (typeof seat.row === 'string' ? seat.row : '')).trim()).filter(Boolean))]
  return list.map((seat, index) => {
    const rowLabel = String(seat.rowLabel ?? seat.rowName ?? (typeof seat.row === 'string' ? seat.row : '')).trim()
    const row = Number(seat.rowIndex ?? seat.rowNumber ?? seat.rowOrder ?? (rowLabel ? rowLabels.indexOf(rowLabel) : (typeof seat.row === 'number' ? seat.row : index)))
    const column = Number(seat.columnIndex ?? seat.columnNumber ?? seat.seatNumber ?? seat.number ?? seat.column ?? index % 12)
    return { ...seat, id: seat.id ?? seat.seatId, label: makeLabel(seat, index), status: getSeatStatus(seat, defaultStatus), row: Number.isFinite(row) ? row : (rowLabel ? rowLabels.indexOf(rowLabel) : index), column: Number.isFinite(column) ? column : index % 12 }
  })
}
