<template>
  <div class="home-page">
    <!-- Hero Section -->
    <section class="hero">
      <nav class="navbar">
        <div class="logo">
          <span class="logo-icon">💬</span>
          <span class="logo-text">LingroChat</span>
        </div>
        <div class="nav-links">
          <router-link to="/features">Funkcje</router-link>
          <router-link to="/docs">Dokumentacja</router-link>
          <router-link to="/login" class="btn-outline">Zaloguj się</router-link>
          <router-link to="/register" class="btn-primary">Wypróbuj za darmo</router-link>
        </div>
      </nav>

      <div class="hero-content">
        <h1>Komunikacja z klientami<br /><span class="highlight">w czasie rzeczywistym</span></h1>
        <p class="hero-subtitle">
          LingroChat to nowoczesny moduł live chat dla platform e-commerce.
          Zwiększ konwersję i popraw obsługę klienta dzięki komunikacji w czasie rzeczywistym.
        </p>
        <div class="hero-buttons">
          <router-link to="/register" class="btn-primary btn-large">
            Rozpocznij za darmo
          </router-link>
          <router-link to="/docs" class="btn-outline btn-large">
            Zobacz dokumentację
          </router-link>
        </div>
      </div>

      <div class="hero-demo">
        <div class="chat-widget-preview">
          <div class="widget-header">
            <span class="dot green"></span>
            <span>Online</span>
          </div>
          <div class="widget-messages">
            <div class="message customer">Cześć! Mam pytanie o produkt</div>
            <div class="message agent">Cześć! Jak mogę Ci pomóc?</div>
            <div class="message customer">Czy jest dostępny w rozmiarze L?</div>
            <div class="message agent">Tak, mamy na stanie! Chcesz złożyć zamówienie?</div>
          </div>
          <div class="widget-input">
            <span>Napisz wiadomość...</span>
            <span class="send-icon">➤</span>
          </div>
        </div>
      </div>
    </section>

    <!-- Features Section -->
    <section class="features" id="features">
      <h2>Wszystko czego potrzebujesz</h2>
      <p class="section-subtitle">Kompleksowe rozwiązanie do obsługi klienta online</p>

      <div class="features-grid">
        <div class="feature-card">
          <span class="feature-icon">⚡</span>
          <h3>Komunikacja w czasie rzeczywistym</h3>
          <p>Błyskawiczna wymiana wiadomości dzięki WebSocket. Bez opóźnień, bez odświeżania strony.</p>
        </div>
        <div class="feature-card">
          <span class="feature-icon">🎨</span>
          <h3>Personalizacja widgetu</h3>
          <p>Dopasuj wygląd czatu do swojej marki. Kolory, teksty, pozycja - wszystko konfigurowalne.</p>
        </div>
        <div class="feature-card">
          <span class="feature-icon">👥</span>
          <h3>Zarządzanie zespołem</h3>
          <p>Dodawaj agentów, przypisuj czaty, monitoruj wydajność zespołu w czasie rzeczywistym.</p>
        </div>
        <div class="feature-card">
          <span class="feature-icon">🔌</span>
          <h3>Prosta integracja</h3>
          <p>Jedna linia kodu JavaScript to wszystko czego potrzebujesz do osadzenia widgetu.</p>
        </div>
        <div class="feature-card">
          <span class="feature-icon">📱</span>
          <h3>Responsywność</h3>
          <p>Widget działa płynnie na wszystkich urządzeniach - desktop, tablet, mobile.</p>
        </div>
        <div class="feature-card">
          <span class="feature-icon">🔒</span>
          <h3>Bezpieczeństwo</h3>
          <p>Szyfrowane połączenie, autoryzacja JWT, kontrola dostępu oparta na domenach.</p>
        </div>
      </div>
    </section>

    <!-- How it works Section -->
    <section class="how-it-works">
      <h2>Jak to działa?</h2>
      <p class="section-subtitle">Trzy proste kroki do lepszej obsługi klienta</p>

      <div class="steps">
        <div class="step">
          <div class="step-number">1</div>
          <h3>Zarejestruj się</h3>
          <p>Stwórz konto i skonfiguruj swoją organizację w dashboardzie.</p>
        </div>
        <div class="step-arrow">→</div>
        <div class="step">
          <div class="step-number">2</div>
          <h3>Wygeneruj klucz API</h3>
          <p>Utwórz klucz API i skopiuj kod do osadzenia widgetu.</p>
        </div>
        <div class="step-arrow">→</div>
        <div class="step">
          <div class="step-number">3</div>
          <h3>Osadź na stronie</h3>
          <p>Wklej snippet JavaScript na swoją stronę i zacznij rozmawiać!</p>
        </div>
      </div>
    </section>

    <!-- CTA Section -->
    <section class="cta">
      <h2>Gotowy na lepszą komunikację?</h2>
      <p>Dołącz do firm, które już używają LingroChat do obsługi swoich klientów.</p>
      <router-link to="/register" class="btn-primary btn-large">
        Rozpocznij za darmo
      </router-link>
    </section>

    <!-- Footer -->
    <footer class="footer">
      <div class="footer-content">
        <div class="footer-brand">
          <span class="logo-icon">💬</span>
          <span class="logo-text">LingroChat</span>
          <p>Moduł komunikacji na żywo dla platform e-commerce</p>
        </div>
        <div class="footer-links">
          <div class="footer-column">
            <h4>Produkt</h4>
            <router-link to="/features">Funkcje</router-link>
            <router-link to="/docs">Dokumentacja</router-link>
          </div>
          <div class="footer-column">
            <h4>Konto</h4>
            <router-link to="/login">Zaloguj się</router-link>
            <router-link to="/register">Rejestracja</router-link>
          </div>
        </div>
      </div>
      <div class="footer-bottom">
        <p>&copy; 2026 LingroChat. Projekt inżynierski.</p>
      </div>
    </footer>
  </div>
</template>

<script setup lang="ts">
// Home page component
</script>

<style scoped>
.home-page {
  color: #1f2937;
}

/* Navbar */
.navbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 60px;
  max-width: 1400px;
  margin: 0 auto;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 24px;
  font-weight: 700;
}

.logo-icon {
  font-size: 28px;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 32px;
}

.nav-links a {
  color: #4b5563;
  text-decoration: none;
  font-weight: 500;
  transition: color 0.2s;
}

.nav-links a:hover {
  color: #4F46E5;
}

/* Buttons */
.btn-primary {
  background: #4F46E5;
  color: white !important;
  padding: 12px 24px;
  border-radius: 8px;
  font-weight: 600;
  text-decoration: none;
  transition: background 0.2s;
}

.btn-primary:hover {
  background: #4338ca;
}

.btn-outline {
  border: 2px solid #e5e7eb;
  color: #374151 !important;
  padding: 10px 22px;
  border-radius: 8px;
  font-weight: 600;
  text-decoration: none;
  transition: all 0.2s;
}

.btn-outline:hover {
  border-color: #4F46E5;
  color: #4F46E5 !important;
}

.btn-large {
  padding: 16px 32px;
  font-size: 16px;
}

/* Hero Section */
.hero {
  background: linear-gradient(135deg, #f5f7ff 0%, #ede9fe 100%);
  min-height: 90vh;
  position: relative;
}

.hero-content {
  text-align: center;
  padding: 80px 20px 40px;
  max-width: 800px;
  margin: 0 auto;
}

.hero h1 {
  font-size: 56px;
  font-weight: 800;
  line-height: 1.2;
  margin-bottom: 24px;
}

.highlight {
  color: #4F46E5;
}

.hero-subtitle {
  font-size: 20px;
  color: #6b7280;
  line-height: 1.6;
  margin-bottom: 40px;
}

.hero-buttons {
  display: flex;
  gap: 16px;
  justify-content: center;
}

/* Chat Widget Preview */
.hero-demo {
  display: flex;
  justify-content: center;
  padding: 40px 20px 80px;
}

.chat-widget-preview {
  background: white;
  border-radius: 16px;
  box-shadow: 0 20px 60px rgba(79, 70, 229, 0.15);
  width: 360px;
  overflow: hidden;
}

.widget-header {
  background: #4F46E5;
  color: white;
  padding: 16px 20px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.dot.green {
  background: #22c55e;
}

.widget-messages {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.message {
  padding: 12px 16px;
  border-radius: 16px;
  max-width: 80%;
  font-size: 14px;
}

.message.customer {
  background: #f3f4f6;
  align-self: flex-start;
}

.message.agent {
  background: #4F46E5;
  color: white;
  align-self: flex-end;
}

.widget-input {
  border-top: 1px solid #e5e7eb;
  padding: 16px 20px;
  display: flex;
  justify-content: space-between;
  color: #9ca3af;
  font-size: 14px;
}

.send-icon {
  color: #4F46E5;
}

/* Features Section */
.features {
  padding: 100px 60px;
  max-width: 1200px;
  margin: 0 auto;
  text-align: center;
}

.features h2 {
  font-size: 40px;
  font-weight: 700;
  margin-bottom: 16px;
}

.section-subtitle {
  font-size: 18px;
  color: #6b7280;
  margin-bottom: 60px;
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 32px;
}

.feature-card {
  background: white;
  padding: 32px;
  border-radius: 16px;
  border: 1px solid #e5e7eb;
  text-align: left;
  transition: all 0.3s;
}

.feature-card:hover {
  border-color: #4F46E5;
  box-shadow: 0 10px 30px rgba(79, 70, 229, 0.1);
  transform: translateY(-4px);
}

.feature-icon {
  font-size: 40px;
  display: block;
  margin-bottom: 16px;
}

.feature-card h3 {
  font-size: 18px;
  margin-bottom: 12px;
}

.feature-card p {
  color: #6b7280;
  line-height: 1.6;
}

/* How it works Section */
.how-it-works {
  background: #f9fafb;
  padding: 100px 60px;
  text-align: center;
}

.how-it-works h2 {
  font-size: 40px;
  font-weight: 700;
  margin-bottom: 16px;
}

.steps {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 40px;
  max-width: 1000px;
  margin: 0 auto;
}

.step {
  background: white;
  padding: 40px 32px;
  border-radius: 16px;
  border: 1px solid #e5e7eb;
  flex: 1;
}

.step-number {
  width: 48px;
  height: 48px;
  background: #4F46E5;
  color: white;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: 700;
  margin: 0 auto 20px;
}

.step h3 {
  font-size: 18px;
  margin-bottom: 12px;
}

.step p {
  color: #6b7280;
  font-size: 14px;
}

.step-arrow {
  font-size: 32px;
  color: #d1d5db;
}

/* CTA Section */
.cta {
  padding: 100px 60px;
  text-align: center;
  background: linear-gradient(135deg, #4F46E5 0%, #7c3aed 100%);
  color: white;
}

.cta h2 {
  font-size: 40px;
  font-weight: 700;
  margin-bottom: 16px;
}

.cta p {
  font-size: 18px;
  opacity: 0.9;
  margin-bottom: 32px;
}

.cta .btn-primary {
  background: white;
  color: #4F46E5 !important;
}

.cta .btn-primary:hover {
  background: #f5f3ff;
}

/* Footer */
.footer {
  background: #1f2937;
  color: white;
  padding: 60px 60px 30px;
}

.footer-content {
  display: flex;
  justify-content: space-between;
  max-width: 1200px;
  margin: 0 auto;
  padding-bottom: 40px;
  border-bottom: 1px solid #374151;
}

.footer-brand .logo-text {
  font-size: 20px;
}

.footer-brand p {
  color: #9ca3af;
  margin-top: 12px;
  font-size: 14px;
}

.footer-links {
  display: flex;
  gap: 80px;
}

.footer-column h4 {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 16px;
  color: #9ca3af;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.footer-column a {
  display: block;
  color: white;
  text-decoration: none;
  padding: 6px 0;
  transition: color 0.2s;
}

.footer-column a:hover {
  color: #4F46E5;
}

.footer-bottom {
  text-align: center;
  padding-top: 30px;
  color: #6b7280;
  font-size: 14px;
}

/* Responsive */
@media (max-width: 1024px) {
  .features-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .navbar {
    padding: 16px 20px;
  }

  .nav-links {
    display: none;
  }

  .hero h1 {
    font-size: 36px;
  }

  .hero-buttons {
    flex-direction: column;
  }

  .features-grid {
    grid-template-columns: 1fr;
  }

  .steps {
    flex-direction: column;
  }

  .step-arrow {
    transform: rotate(90deg);
  }

  .footer-content {
    flex-direction: column;
    gap: 40px;
  }
}

/* ============ ANIMACJE ============ */

/* Navbar wejście */
.navbar {
  animation: navSlideDown 0.6s ease;
}

@keyframes navSlideDown {
  from {
    opacity: 0;
    transform: translateY(-30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Logo animation */
.logo {
  animation: logoWobble 0.8s ease;
}

@keyframes logoWobble {
  0% { opacity: 0; transform: scale(0.5) rotate(-10deg); }
  50% { transform: scale(1.1) rotate(5deg); }
  100% { opacity: 1; transform: scale(1) rotate(0); }
}

.logo-icon {
  display: inline-block;
  animation: iconFloat 3s ease-in-out infinite;
}

@keyframes iconFloat {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-5px); }
}

/* Hero content */
.hero-content h1 {
  animation: heroTitle 0.8s ease;
}

@keyframes heroTitle {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.hero-content h1 .highlight {
  animation: highlightGlow 2s ease-in-out infinite alternate;
}

@keyframes highlightGlow {
  from { text-shadow: 0 0 20px rgba(79, 70, 229, 0.3); }
  to { text-shadow: 0 0 30px rgba(79, 70, 229, 0.6); }
}

.hero-subtitle {
  animation: subtitleFade 0.8s ease 0.2s forwards;
  opacity: 0;
}

@keyframes subtitleFade {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.hero-buttons {
  animation: buttonsSlide 0.8s ease 0.4s forwards;
  opacity: 0;
}

@keyframes buttonsSlide {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Hero demo widget */
.hero-demo {
  animation: demoSlideUp 1s ease 0.5s forwards;
  opacity: 0;
}

@keyframes demoSlideUp {
  from {
    opacity: 0;
    transform: translateY(50px) scale(0.9);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.chat-widget-preview {
  animation: widgetFloat 4s ease-in-out infinite;
}

@keyframes widgetFloat {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-15px); }
}

/* Widget messages animation */
.widget-messages .message {
  animation: messageAppear 0.5s ease forwards;
  opacity: 0;
}

.widget-messages .message:nth-child(1) { animation-delay: 1s; }
.widget-messages .message:nth-child(2) { animation-delay: 1.5s; }
.widget-messages .message:nth-child(3) { animation-delay: 2s; }
.widget-messages .message:nth-child(4) { animation-delay: 2.5s; }

@keyframes messageAppear {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Feature cards */
.feature-card {
  animation: featureCardIn 0.5s ease forwards;
  opacity: 0;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.feature-card:nth-child(1) { animation-delay: 0.1s; }
.feature-card:nth-child(2) { animation-delay: 0.2s; }
.feature-card:nth-child(3) { animation-delay: 0.3s; }
.feature-card:nth-child(4) { animation-delay: 0.4s; }
.feature-card:nth-child(5) { animation-delay: 0.5s; }
.feature-card:nth-child(6) { animation-delay: 0.6s; }

@keyframes featureCardIn {
  from {
    opacity: 0;
    transform: translateY(40px) scale(0.9);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.feature-card:hover {
  transform: translateY(-10px);
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.15);
}

.feature-icon {
  display: inline-block;
  transition: transform 0.3s ease;
}

.feature-card:hover .feature-icon {
  transform: scale(1.2) rotate(10deg);
}

/* Steps animation */
.step {
  animation: stepSlideIn 0.6s ease forwards;
  opacity: 0;
  transition: transform 0.3s ease;
}

.step:nth-child(1) { animation-delay: 0.2s; }
.step:nth-child(2) { animation-delay: 0.4s; }
.step:nth-child(3) { animation-delay: 0.6s; }
.step:nth-child(4) { animation-delay: 0.8s; }
.step:nth-child(5) { animation-delay: 1s; }

@keyframes stepSlideIn {
  from {
    opacity: 0;
    transform: translateX(-30px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.step:hover {
  transform: translateY(-5px);
}

.step-number {
  transition: transform 0.3s ease, background 0.3s ease;
}

.step:hover .step-number {
  transform: scale(1.1);
  background: linear-gradient(135deg, #4F46E5, #7C3AED);
}

/* Step arrows */
.step-arrow {
  animation: arrowBounce 1.5s ease-in-out infinite;
}

@keyframes arrowBounce {
  0%, 100% { transform: translateX(0); }
  50% { transform: translateX(5px); }
}

/* CTA Section */
.cta {
  position: relative;
  overflow: hidden;
}

.cta::before {
  content: '';
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle, rgba(255,255,255,0.1) 0%, transparent 50%);
  animation: ctaShine 8s linear infinite;
}

@keyframes ctaShine {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

/* Button animations */
.btn-primary {
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  position: relative;
  overflow: hidden;
}

.btn-primary:hover {
  transform: translateY(-3px);
  box-shadow: 0 10px 30px rgba(79, 70, 229, 0.4);
}

.btn-primary::after {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 0;
  height: 0;
  background: rgba(255,255,255,0.2);
  border-radius: 50%;
  transform: translate(-50%, -50%);
  transition: width 0.4s ease, height 0.4s ease;
}

.btn-primary:active::after {
  width: 300px;
  height: 300px;
}

.btn-outline {
  transition: all 0.2s ease;
}

.btn-outline:hover {
  transform: translateY(-2px);
  background: rgba(79, 70, 229, 0.1);
}

/* Footer links hover */
.footer-column a {
  position: relative;
}

.footer-column a::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  width: 0;
  height: 2px;
  background: #4F46E5;
  transition: width 0.2s ease;
}

.footer-column a:hover::after {
  width: 100%;
}

/* Section titles */
section h2 {
  animation: titleFadeIn 0.6s ease;
}

@keyframes titleFadeIn {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* Online dot pulse */
.dot.green {
  animation: dotPulse 2s ease-in-out infinite;
}

@keyframes dotPulse {
  0%, 100% { opacity: 1; box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.7); }
  50% { opacity: 0.8; box-shadow: 0 0 0 6px rgba(34, 197, 94, 0); }
}
</style>

