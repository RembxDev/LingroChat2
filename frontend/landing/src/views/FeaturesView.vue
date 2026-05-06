<template>
  <div class="features-page">
    <nav class="navbar">
      <router-link to="/" class="logo">
        <span class="logo-icon">💬</span>
        <span class="logo-text">LingroChat</span>
      </router-link>
      <div class="nav-links">
        <router-link to="/features">Funkcje</router-link>
        <router-link to="/docs">Dokumentacja</router-link>
        <router-link to="/login" class="btn-outline">Zaloguj się</router-link>
        <router-link to="/register" class="btn-primary">Wypróbuj za darmo</router-link>
      </div>
    </nav>

    <main class="content">
      <header class="page-header">
        <h1>Funkcje LingroChat</h1>
        <p>Poznaj wszystkie możliwości naszego systemu komunikacji na żywo</p>
      </header>

      <section class="feature-section">
        <div class="feature-content">
          <span class="feature-badge">Widget</span>
          <h2>Elegancki widget czatu</h2>
          <p>
            Widget LingroChat można łatwo osadzić na dowolnej stronie internetowej.
            Responsywny design zapewnia doskonałe działanie na wszystkich urządzeniach.
          </p>
          <ul class="feature-list">
            <li>✓ Personalizacja kolorów i tekstów</li>
            <li>✓ Animacje i wskaźnik pisania</li>
            <li>✓ Wiadomość powitalna</li>
            <li>✓ Wskaźnik statusu online/offline</li>
          </ul>
        </div>
        <div class="feature-visual widget-demo">
          <div class="mini-widget">
            <div class="mini-header">💬 Czat</div>
            <div class="mini-body">
              <div class="mini-msg left">Cześć!</div>
              <div class="mini-msg right">Hej, jak mogę pomóc?</div>
            </div>
          </div>
        </div>
      </section>

      <section class="feature-section reverse">
        <div class="feature-content">
          <span class="feature-badge">Dashboard</span>
          <h2>Panel dla agentów</h2>
          <p>
            Intuicyjny dashboard pozwala zespołowi obsługi klienta efektywnie zarządzać
            wszystkimi rozmowami z jednego miejsca.
          </p>
          <ul class="feature-list">
            <li>✓ Lista wszystkich czatów w czasie rzeczywistym</li>
            <li>✓ Przypisywanie rozmów do agentów</li>
            <li>✓ Podgląd historii wiadomości</li>
            <li>✓ Powiadomienia o nowych wiadomościach</li>
          </ul>
        </div>
        <div class="feature-visual dashboard-demo">
          <div class="dashboard-mock">
            <div class="dash-sidebar">
              <div class="dash-item active">Klient #1</div>
              <div class="dash-item">Klient #2</div>
              <div class="dash-item">Klient #3</div>
            </div>
            <div class="dash-chat">
              <div class="dash-header">Czat z Klient #1</div>
            </div>
          </div>
        </div>
      </section>

      <section class="feature-section">
        <div class="feature-content">
          <span class="feature-badge">WebSocket</span>
          <h2>Komunikacja w czasie rzeczywistym</h2>
          <p>
            Dzięki technologii WebSocket wiadomości są dostarczane natychmiastowo,
            bez żadnych opóźnień ani konieczności odświeżania strony.
          </p>
          <ul class="feature-list">
            <li>✓ Natychmiastowe dostarczanie wiadomości</li>
            <li>✓ Wskaźnik "pisze..."</li>
            <li>✓ Automatyczna rekonekcja</li>
            <li>✓ Heartbeat dla utrzymania połączenia</li>
          </ul>
        </div>
        <div class="feature-visual realtime-demo">
          <div class="realtime-graphic">
            <div class="rt-client">Widget</div>
            <div class="rt-arrows">
              <span>←→</span>
              <small>WebSocket</small>
            </div>
            <div class="rt-server">Serwer</div>
          </div>
        </div>
      </section>

      <section class="feature-section reverse">
        <div class="feature-content">
          <span class="feature-badge">Bezpieczeństwo</span>
          <h2>Pełne zabezpieczenia</h2>
          <p>
            LingroChat implementuje najlepsze praktyki bezpieczeństwa, chroniąc
            dane Twoje i Twoich klientów.
          </p>
          <ul class="feature-list">
            <li>✓ Autoryzacja JWT</li>
            <li>✓ Klucze API z kontrolą domen</li>
            <li>✓ Szyfrowane połączenia</li>
            <li>✓ Zarządzanie rolami (Admin/Agent)</li>
          </ul>
        </div>
        <div class="feature-visual security-demo">
          <div class="security-graphic">
            <span class="shield">🔒</span>
            <span>Bezpieczne połączenie</span>
          </div>
        </div>
      </section>
    </main>

    <section class="cta">
      <h2>Gotowy aby zacząć?</h2>
      <p>Wypróbuj LingroChat za darmo i przekonaj się sam!</p>
      <router-link to="/register" class="btn-primary btn-large">
        Utwórz darmowe konto
      </router-link>
    </section>
  </div>
</template>

<script setup lang="ts">
// Features page
</script>

<style scoped>
.features-page {
  min-height: 100vh;
  color: #1f2937;
}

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
  text-decoration: none;
  color: inherit;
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

.btn-primary {
  background: #4F46E5;
  color: white !important;
  padding: 12px 24px;
  border-radius: 8px;
  font-weight: 600;
  text-decoration: none;
}

.btn-outline {
  border: 2px solid #e5e7eb;
  color: #374151 !important;
  padding: 10px 22px;
  border-radius: 8px;
  font-weight: 600;
  text-decoration: none;
}

.btn-large {
  padding: 16px 32px;
  font-size: 16px;
}

.content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 40px 60px;
}

.page-header {
  text-align: center;
  margin-bottom: 80px;
}

.page-header h1 {
  font-size: 48px;
  font-weight: 800;
  margin-bottom: 16px;
}

.page-header p {
  font-size: 20px;
  color: #6b7280;
}

.feature-section {
  display: flex;
  align-items: center;
  gap: 80px;
  margin-bottom: 100px;
}

.feature-section.reverse {
  flex-direction: row-reverse;
}

.feature-content {
  flex: 1;
}

.feature-badge {
  background: #ede9fe;
  color: #4F46E5;
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.feature-content h2 {
  font-size: 32px;
  margin: 20px 0 16px;
}

.feature-content p {
  color: #6b7280;
  font-size: 16px;
  line-height: 1.7;
  margin-bottom: 24px;
}

.feature-list {
  list-style: none;
  padding: 0;
}

.feature-list li {
  padding: 8px 0;
  color: #374151;
}

.feature-visual {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 300px;
}

/* Mini Widget Demo */
.mini-widget {
  background: white;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.1);
  width: 280px;
  overflow: hidden;
}

.mini-header {
  background: #4F46E5;
  color: white;
  padding: 16px;
  font-weight: 600;
}

.mini-body {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.mini-msg {
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 14px;
  max-width: 70%;
}

.mini-msg.left {
  background: #f3f4f6;
  align-self: flex-start;
}

.mini-msg.right {
  background: #4F46E5;
  color: white;
  align-self: flex-end;
}

/* Dashboard Demo */
.dashboard-mock {
  background: white;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.1);
  width: 400px;
  display: flex;
  overflow: hidden;
}

.dash-sidebar {
  background: #f9fafb;
  width: 140px;
  padding: 12px;
  border-right: 1px solid #e5e7eb;
}

.dash-item {
  padding: 10px 12px;
  border-radius: 6px;
  font-size: 13px;
  margin-bottom: 6px;
  color: #6b7280;
}

.dash-item.active {
  background: #4F46E5;
  color: white;
}

.dash-chat {
  flex: 1;
  padding: 16px;
}

.dash-header {
  font-weight: 600;
  color: #374151;
}

/* Realtime Demo */
.realtime-graphic {
  display: flex;
  align-items: center;
  gap: 24px;
}

.rt-client,
.rt-server {
  background: white;
  padding: 24px 32px;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.1);
  font-weight: 600;
}

.rt-arrows {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: #4F46E5;
}

.rt-arrows span {
  font-size: 24px;
}

.rt-arrows small {
  font-size: 12px;
  color: #6b7280;
}

/* Security Demo */
.security-graphic {
  background: white;
  padding: 40px 60px;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.1);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.shield {
  font-size: 64px;
}

.security-graphic span:last-child {
  color: #22c55e;
  font-weight: 600;
}

/* CTA */
.cta {
  text-align: center;
  padding: 80px 20px;
  background: linear-gradient(135deg, #4F46E5 0%, #7c3aed 100%);
  color: white;
}

.cta h2 {
  font-size: 36px;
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

@media (max-width: 768px) {
  .navbar {
    padding: 16px 20px;
  }

  .nav-links {
    display: none;
  }

  .content {
    padding: 40px 20px;
  }

  .feature-section,
  .feature-section.reverse {
    flex-direction: column;
    gap: 40px;
  }
}
</style>

