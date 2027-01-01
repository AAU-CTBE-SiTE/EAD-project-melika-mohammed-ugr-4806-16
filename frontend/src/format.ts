// 3000 becomes "ETB 3,000" and 250.5 becomes "ETB 250.50".
export function money(amount: number) {
  const decimals = Number.isInteger(amount) ? 0 : 2
  return 'ETB ' + amount.toLocaleString('en-US', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  })
}

// "2027-02-05" becomes "5 Feb 2027".
export function date(isoDate: string) {
  return parse(isoDate).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' })
}

// "2027-01-01T19:12:53Z" becomes "1 Jan 2027", in the time zone of the reader.
export function dayOf(instant: string) {
  return new Date(instant).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' })
}

// Whole days from today. It is negative when the date has passed.
export function daysUntil(isoDate: string) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return Math.round((parse(isoDate).getTime() - today.getTime()) / 86_400_000)
}

// "in 12 days", "today" or "3 days ago".
export function daysFromNow(isoDate: string) {
  return new Intl.RelativeTimeFormat('en', { numeric: 'auto' }).format(daysUntil(isoDate), 'day')
}

export function greeting() {
  const hour = new Date().getHours()
  if (hour < 12) return 'Good morning'
  return hour < 18 ? 'Good afternoon' : 'Good evening'
}

// new Date("2027-02-05") would mean midnight in London. This is midnight here.
function parse(isoDate: string) {
  const [year, month, day] = isoDate.split('-').map(Number)
  return new Date(year, month - 1, day)
}
