import './AboutPage.css'

const featureGroups = [
  {
    title: 'Authentication and security',
    items: [
      'Email/password login and Google OAuth',
      'JWT access tokens with refresh-token rotation',
      'Optional 2FA with TOTP and recovery codes',
      'reCAPTCHA protection during registration',
    ],
  },
  {
    title: 'Storefront functionality',
    items: [
      'Category-based product catalog and search',
      'Product pages with images, ratings, and stock',
      'Guest cart and signed-in cart support',
      'Checkout flow with delivery selection and Stripe card payment',
    ],
  },
  {
    title: 'Order handling',
    items: [
      'Order creation and status tracking',
      'Shipping and payment data persistence',
      'Order cancellation and refund workflow support',
      'Support ticket form for customer issues',
    ],
  },
]

const stack = [
  ['Frontend', 'React, TypeScript, Vite'],
  ['Backend', 'Spring Boot, Java 21, Spring Security'],
  ['Database', 'PostgreSQL'],
  ['Payments', 'Stripe'],
  ['Messaging', 'RabbitMQ'],
  ['Deployment', 'Docker Compose with HTTPS for local development'],
]

export default function AboutPage() {
  return (
    <main className="about-page">
      <div className="about-shell">
        <section className="about-hero">
          <div className="about-hero-copy">
            <p className="about-kicker">About this project</p>
            <h1>I Love Shopping</h1>
            <p>
              This is a school project for building a modern e-commerce application with a React frontend,
              Spring Boot backend, PostgreSQL database, and Stripe payment integration.
            </p>
          </div>
          <div className="about-highlight-card">
            <strong>Project goal</strong>
            <p>
              Build a secure and usable online store that supports browsing products, managing carts,
              placing orders, and handling account-related flows such as authentication and profile management.
            </p>
          </div>
        </section>

        <section className="about-grid">
          <article className="about-card">
            <p className="about-kicker">Scope</p>
            <h2>What the application includes</h2>
            <p>
              The project covers the main parts of an online store: product catalog management, customer
              authentication, shopping cart behavior, checkout, payment processing, and order tracking.
            </p>
            <p>
              It also includes supporting features such as address handling, review submission, support
              requests, and admin-facing product management tools.
            </p>
          </article>

          <article className="about-card">
            <p className="about-kicker">Architecture</p>
            <h2>How it is structured</h2>
            <p>
              The frontend and backend are separated. React handles the user interface, while Spring Boot
              exposes REST APIs for business logic, security, catalog data, cart operations, and order flows.
            </p>
            <p>
              PostgreSQL stores application data, and RabbitMQ is used for asynchronous processing in payment
              and order-related workflows.
            </p>
          </article>
        </section>

        <section className="about-card">
          <div className="about-section-header">
            <div>
              <p className="about-kicker">Key functionality</p>
              <h2>Main features</h2>
            </div>
          </div>

          <div className="about-feature-grid">
            {featureGroups.map((group) => (
              <article key={group.title} className="about-feature-card">
                <h3>{group.title}</h3>
                <ul>
                  {group.items.map((item) => (
                    <li key={item}>{item}</li>
                  ))}
                </ul>
              </article>
            ))}
          </div>
        </section>

        <section className="about-card">
          <div className="about-section-header">
            <div>
              <p className="about-kicker">Technology</p>
              <h2>Tech stack</h2>
            </div>
          </div>

          <div className="about-stack-table" role="table" aria-label="Project technology stack">
            {stack.map(([label, value]) => (
              <div key={label} className="about-stack-row" role="row">
                <span className="about-stack-label" role="cell">{label}</span>
                <span className="about-stack-value" role="cell">{value}</span>
              </div>
            ))}
          </div>
        </section>
      </div>
    </main>
  )
}
