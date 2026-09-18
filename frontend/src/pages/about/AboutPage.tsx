import './AboutPage.css'

const teamMembers = [
  {
    name: 'Marta Kovacs',
    role: 'Founder and Merchandising Lead',
    bio: 'Builds the product mix and keeps the catalog focused on practical, high-quality finds rather than filler.',
  },
  {
    name: 'Noah Jensen',
    role: 'Customer Experience Manager',
    bio: 'Shapes fulfillment, support, and post-purchase flows so shopping stays clear from product page to delivery.',
  },
  {
    name: 'Aisha Rahman',
    role: 'Operations and Supplier Partnerships',
    bio: 'Works with brands and logistics partners to keep delivery promises realistic and inventory dependable.',
  },
]

const socialLinks = [
  { label: 'Instagram', href: 'https://www.instagram.com/' },
  { label: 'Facebook', href: 'https://www.facebook.com/' },
  { label: 'LinkedIn', href: 'https://www.linkedin.com/' },
  { label: 'X', href: 'https://x.com/' },
]

export default function AboutPage() {
  return (
    <main className="about-page">
      <div className="about-shell">
        <section className="about-hero">
          <div>
            <p className="about-kicker">About the company</p>
            <h1>I Love Shopping builds a cleaner way to discover everyday products online.</h1>
            <p>
              We are an ecommerce team focused on curated shopping, practical delivery, and clearer product information.
              The goal is simple: make online retail easier to trust and easier to use.
            </p>
          </div>
          <div className="about-highlight-card">
            <strong>What we focus on</strong>
            <ul>
              <li>Curated catalog instead of endless clutter</li>
              <li>Transparent product details and ratings</li>
              <li>Reliable support before and after checkout</li>
            </ul>
          </div>
        </section>

        <section className="about-grid">
          <article className="about-card">
            <p className="about-kicker">Company</p>
            <h2>Who we are</h2>
            <p>
              I Love Shopping is a digital retail company built around thoughtful product curation across electronics,
              fashion, home, sports, and books. We aim to present products with enough information for confident buying,
              without forcing customers through noisy interfaces or unclear checkout flows.
            </p>
          </article>

          <article className="about-card">
            <p className="about-kicker">Mission</p>
            <h2>Why we exist</h2>
            <p>
              Our mission is to make online shopping feel informed, efficient, and dependable. That means better product
              discovery, honest ratings, realistic delivery expectations, and support channels that actually go somewhere.
            </p>
          </article>
        </section>

        <section className="about-team-section about-card">
          <div className="about-section-header">
            <div>
              <p className="about-kicker">Team</p>
              <h2>The people behind the store</h2>
            </div>
          </div>

          <div className="about-team-grid">
            {teamMembers.map((member) => (
              <article key={member.name} className="about-team-card">
                <div className="about-avatar" aria-hidden="true">
                  {member.name
                    .split(' ')
                    .map((part) => part[0])
                    .join('')}
                </div>
                <strong>{member.name}</strong>
                <span>{member.role}</span>
                <p>{member.bio}</p>
              </article>
            ))}
          </div>
        </section>

        <section className="about-card about-social-section">
          <div className="about-section-header">
            <div>
              <p className="about-kicker">Social</p>
              <h2>Stay connected</h2>
            </div>
            <p>Follow our channels for product launches, editorial picks, and service updates.</p>
          </div>

          <div className="about-social-links">
            {socialLinks.map((link) => (
              <a key={link.label} href={link.href} target="_blank" rel="noreferrer" className="about-social-link">
                {link.label}
              </a>
            ))}
          </div>
        </section>
      </div>
    </main>
  )
}