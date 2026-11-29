import { Link } from 'react-router-dom'

export default function NotFoundPage({ message = 'This page does not exist.' }) {
  return (
    <section className="empty-state">
      <h1>Not found</h1>
      <p>{message}</p>
      <Link to="/" className="button button--secondary">Back to events</Link>
    </section>
  )
}
