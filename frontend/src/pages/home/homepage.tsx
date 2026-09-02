import { useAuth } from '../../context/useAuth'

function HomePage() {
  const { isAuthenticated, checkingUser, userError, userName, checkUser } = useAuth()

  return (
    <main className="home-page">
      <section className="home-content">
        <p className="home-kicker">Your account</p>
        <h2>{isAuthenticated ? 'Good to see you' : 'Your shopping space starts here'}</h2>
        <p>Your shopping space is ready. More products and personal recommendations are coming soon.</p>

        {isAuthenticated && (
          <div className="user-check">
            <button type="button" className="check-user-button" onClick={checkUser} disabled={checkingUser}>
              {checkingUser ? 'Checking...' : 'Check my user name'}
            </button>
            {userName && <p className="user-result">{userName}</p>}
            {userError && <p className="user-error">{userError}</p>}
          </div>
        )}
      </section>
    </main>
  )
}

export default HomePage
