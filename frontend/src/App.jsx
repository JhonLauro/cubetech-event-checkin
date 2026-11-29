import { Route, Routes } from 'react-router-dom'
import Layout from './shared/Layout.jsx'
import NotFoundPage from './shared/NotFoundPage.jsx'
import EventListPage from './features/events/EventListPage.jsx'
import EventDetailsPage from './features/events/EventDetailsPage.jsx'
import RegisterPage from './features/registration/RegisterPage.jsx'
import TicketPage from './features/tickets/TicketPage.jsx'
import FindTicketPage from './features/tickets/FindTicketPage.jsx'
import RequireStaff from './features/staff/RequireStaff.jsx'
import StaffLoginPage from './features/staff/StaffLoginPage.jsx'
import StaffHomePage from './features/staff/StaffHomePage.jsx'
import CheckInPage from './features/checkin/CheckInPage.jsx'
import AttendeesPage from './features/attendees/AttendeesPage.jsx'
import EventFormPage from './features/staff/EventFormPage.jsx'

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        {/* Attendee pages (public) */}
        <Route index element={<EventListPage />} />
        <Route path="events/:eventId" element={<EventDetailsPage />} />
        <Route path="events/:eventId/register" element={<RegisterPage />} />
        <Route path="tickets/find" element={<FindTicketPage />} />
        <Route path="tickets/:ticketCode" element={<TicketPage />} />

        {/* Staff pages: everything under /staff except sign-in needs a signed-in staff user */}
        <Route path="staff/login" element={<StaffLoginPage />} />
        <Route path="staff" element={<RequireStaff />}>
          <Route index element={<StaffHomePage />} />
          <Route path="events/:eventId/checkin" element={<CheckInPage />} />
          <Route path="events/:eventId/attendees" element={<AttendeesPage />} />
          <Route path="events/new" element={<EventFormPage />} />
          <Route path="events/:eventId/edit" element={<EventFormPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>

        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
