<template>
  <div class="docs-page">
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

    <div class="docs-layout">
      <aside class="docs-sidebar">
        <nav>
          <h4>Wprowadzenie</h4>
          <a href="#getting-started" @click.prevent="scrollTo('getting-started')">Rozpoczęcie pracy</a>
          <a href="#installation" @click.prevent="scrollTo('installation')">Instalacja widgetu</a>

          <h4>Konfiguracja</h4>
          <a href="#api-keys" @click.prevent="scrollTo('api-keys')">Klucze API</a>
          <a href="#customization" @click.prevent="scrollTo('customization')">Personalizacja</a>

          <h4>Dashboard</h4>
          <a href="#agents" @click.prevent="scrollTo('agents')">Zarządzanie agentami</a>
          <a href="#chats" @click.prevent="scrollTo('chats')">Obsługa czatów</a>
        </nav>
      </aside>

      <main class="docs-content">
        <section id="getting-started">
          <h1>Dokumentacja LingroChat</h1>
          <p class="lead">
            Kompletny przewodnik po integracji i konfiguracji systemu LingroChat
            na Twojej platformie e-commerce.
          </p>

          <h2>Rozpoczęcie pracy</h2>
          <p>
            LingroChat składa się z trzech głównych komponentów:
          </p>
          <ol>
            <li><strong>Widget</strong> - komponent osadzany na stronie sklepu</li>
            <li><strong>Dashboard</strong> - panel dla zespołu obsługi klienta</li>
            <li><strong>API</strong> - backend obsługujący całą komunikację</li>
          </ol>

          <div class="info-box">
            <strong>💡 Ważne:</strong> Aby rozpocząć, musisz najpierw utworzyć konto
            i wygenerować klucz API w panelu administracyjnym.
          </div>
        </section>

        <section id="installation">
          <h2>Instalacja widgetu</h2>
          <p>
            Aby osadzić widget LingroChat na swojej stronie, wystarczy dodać
            poniższy snippet JavaScript przed tagiem <code>&lt;/body&gt;</code>:
          </p>

          <div class="code-block">
            <div class="code-header">
              <span>HTML</span>
              <button @click="copyCode('installation')" class="copy-btn">📋 Kopiuj</button>
            </div>
            <pre><code>&lt;script&gt;
  (function(w, d, s, o) {
    var j = d.createElement(s);
    j.async = true;
    j.src = 'https://your-server.com/widget.js';
    j.onload = function() {
      w.LingroChat.init({
        apiKey: 'TWÓJ_KLUCZ_API'
      });
    };
    d.head.appendChild(j);
  })(window, document, 'script');
&lt;/script&gt;</code></pre>
          </div>

          <h3>Opcje konfiguracji widgetu</h3>
          <div class="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Opcja</th>
                  <th>Typ</th>
                  <th>Domyślnie</th>
                  <th>Opis</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td><code>apiKey</code></td>
                  <td>string</td>
                  <td>—</td>
                  <td>Wymagany. Klucz API z dashboardu.</td>
                </tr>
                <tr>
                  <td><code>position</code></td>
                  <td>string</td>
                  <td>'bottom-right'</td>
                  <td>Pozycja widgetu: 'bottom-right' lub 'bottom-left'</td>
                </tr>
                <tr>
                  <td><code>primaryColor</code></td>
                  <td>string</td>
                  <td>'#4F46E5'</td>
                  <td>Główny kolor widgetu (HEX)</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section id="api-keys">
          <h2>Klucze API</h2>
          <p>
            Klucze API służą do autoryzacji widgetu na Twojej stronie.
            Każdy klucz może być ograniczony do konkretnej domeny dla bezpieczeństwa.
          </p>

          <h3>Tworzenie klucza API</h3>
          <ol>
            <li>Zaloguj się do dashboardu LingroChat</li>
            <li>Przejdź do sekcji <strong>Klucze API</strong></li>
            <li>Kliknij <strong>+ Nowy klucz</strong></li>
            <li>Podaj nazwę klucza i opcjonalnie dozwoloną domenę</li>
            <li>Skopiuj wygenerowany klucz - jest widoczny tylko raz!</li>
          </ol>

          <div class="warning-box">
            <strong>⚠️ Uwaga:</strong> Klucz API jest pokazywany tylko raz po utworzeniu.
            Zapisz go w bezpiecznym miejscu. Jeśli go zgubisz, musisz utworzyć nowy.
          </div>
        </section>

        <section id="customization">
          <h2>Personalizacja</h2>
          <p>
            Widget LingroChat można dostosować do wyglądu Twojej strony.
            Opcje personalizacji są dostępne w ustawieniach organizacji.
          </p>

          <h3>Dostępne opcje</h3>
          <ul>
            <li><strong>Kolor główny</strong> - zmienia kolor nagłówka i przycisków</li>
            <li><strong>Wiadomość powitalna</strong> - pierwsza wiadomość widoczna dla klienta</li>
            <li><strong>Nazwa organizacji</strong> - wyświetlana w nagłówku widgetu</li>
          </ul>
        </section>

        <section id="agents">
          <h2>Zarządzanie agentami</h2>
          <p>
            Administrator może dodawać i zarządzać kontami agentów obsługi klienta.
          </p>

          <h3>Dodawanie nowego agenta</h3>
          <ol>
            <li>Przejdź do sekcji <strong>Ustawienia</strong> w dashboardzie</li>
            <li>Wybierz zakładkę <strong>Zespół</strong></li>
            <li>Kliknij <strong>Dodaj agenta</strong></li>
            <li>Podaj email i dane nowego członka zespołu</li>
            <li>Agent otrzyma zaproszenie na podany adres email</li>
          </ol>

          <h3>Role użytkowników</h3>
          <div class="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Rola</th>
                  <th>Uprawnienia</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td><strong>Admin</strong></td>
                  <td>Pełny dostęp: czaty, ustawienia, klucze API, zarządzanie zespołem</td>
                </tr>
                <tr>
                  <td><strong>Agent</strong></td>
                  <td>Obsługa czatów, zmiana statusu, podgląd historii</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section id="chats">
          <h2>Obsługa czatów</h2>
          <p>
            Panel czatów umożliwia agentom prowadzenie rozmów z klientami w czasie rzeczywistym.
          </p>

          <h3>Przepływ pracy</h3>
          <ol>
            <li><strong>Nowy czat</strong> - gdy klient wysyła pierwszą wiadomość, czat pojawia się ze statusem "Oczekuje"</li>
            <li><strong>Przyjęcie czatu</strong> - agent klika "Przyjmij czat" aby rozpocząć rozmowę</li>
            <li><strong>Rozmowa</strong> - wymiana wiadomości w czasie rzeczywistym</li>
            <li><strong>Zamknięcie</strong> - agent zamyka czat po zakończeniu sprawy</li>
          </ol>

          <h3>Statusy czatów</h3>
          <ul>
            <li><span class="status-badge pending">Oczekuje</span> - nowy czat, żaden agent nie przyjął</li>
            <li><span class="status-badge active">Aktywny</span> - trwająca rozmowa z przypisanym agentem</li>
            <li><span class="status-badge closed">Zamknięty</span> - zakończona rozmowa</li>
          </ul>
        </section>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
const scrollTo = (id: string) => {
  const element = document.getElementById(id)
  if (element) {
    element.scrollIntoView({ behavior: 'smooth' })
  }
}

const copyCode = (section: string) => {
  let code = ''
  if (section === 'installation') {
    code = `<script>
  (function(w, d, s, o) {
    var j = d.createElement(s);
    j.async = true;
    j.src = 'https://your-server.com/widget.js';
    j.onload = function() {
      w.LingroChat.init({
        apiKey: 'TWÓJ_KLUCZ_API'
      });
    };
    d.head.appendChild(j);
  })(window, document, 'script');
<\/script>`
  }
  navigator.clipboard.writeText(code)
  alert('Kod skopiowany do schowka!')
}
</script>

<style scoped>
.docs-page {
  min-height: 100vh;
  color: #1f2937;
  background: #f9fafb;
}

.navbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 60px;
  max-width: 1400px;
  margin: 0 auto;
  background: white;
  border-bottom: 1px solid #e5e7eb;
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
}

.btn-outline {
  border: 2px solid #e5e7eb;
  color: #374151 !important;
  padding: 10px 22px;
  border-radius: 8px;
  font-weight: 600;
}

.docs-layout {
  display: flex;
  max-width: 1400px;
  margin: 0 auto;
  min-height: calc(100vh - 80px);
}

.docs-sidebar {
  width: 260px;
  padding: 32px 24px;
  background: white;
  border-right: 1px solid #e5e7eb;
  position: sticky;
  top: 0;
  height: calc(100vh - 80px);
  overflow-y: auto;
}

.docs-sidebar h4 {
  font-size: 12px;
  font-weight: 600;
  color: #9ca3af;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  margin: 24px 0 12px;
}

.docs-sidebar h4:first-child {
  margin-top: 0;
}

.docs-sidebar a {
  display: block;
  padding: 8px 12px;
  color: #4b5563;
  text-decoration: none;
  border-radius: 6px;
  font-size: 14px;
  transition: all 0.2s;
}

.docs-sidebar a:hover {
  background: #f3f4f6;
  color: #4F46E5;
}

.docs-content {
  flex: 1;
  padding: 48px 80px;
  max-width: 900px;
}

.docs-content h1 {
  font-size: 40px;
  font-weight: 800;
  margin-bottom: 16px;
}

.lead {
  font-size: 18px;
  color: #6b7280;
  line-height: 1.7;
  margin-bottom: 48px;
}

.docs-content h2 {
  font-size: 28px;
  font-weight: 700;
  margin: 48px 0 16px;
  padding-top: 24px;
  border-top: 1px solid #e5e7eb;
}

.docs-content section:first-child h2:first-of-type {
  border-top: none;
  padding-top: 0;
}

.docs-content h3 {
  font-size: 20px;
  font-weight: 600;
  margin: 32px 0 12px;
}

.docs-content p {
  color: #374151;
  line-height: 1.7;
  margin-bottom: 16px;
}

.docs-content ol,
.docs-content ul {
  margin: 16px 0 24px 24px;
  color: #374151;
}

.docs-content li {
  margin-bottom: 8px;
  line-height: 1.6;
}

.docs-content code {
  background: #f3f4f6;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 14px;
  font-family: 'Consolas', monospace;
}

.code-block {
  background: #1f2937;
  border-radius: 12px;
  overflow: hidden;
  margin: 24px 0;
}

.code-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: #374151;
  color: #9ca3af;
  font-size: 13px;
}

.copy-btn {
  background: #4b5563;
  border: none;
  color: white;
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 12px;
  cursor: pointer;
  transition: background 0.2s;
}

.copy-btn:hover {
  background: #6b7280;
}

.code-block pre {
  margin: 0;
  padding: 20px;
  overflow-x: auto;
}

.code-block code {
  background: none;
  color: #e5e7eb;
  font-size: 14px;
  line-height: 1.6;
}

.info-box {
  background: #eff6ff;
  border-left: 4px solid #3b82f6;
  padding: 16px 20px;
  border-radius: 0 8px 8px 0;
  margin: 24px 0;
}

.warning-box {
  background: #fffbeb;
  border-left: 4px solid #f59e0b;
  padding: 16px 20px;
  border-radius: 0 8px 8px 0;
  margin: 24px 0;
}

.table-wrapper {
  overflow-x: auto;
  margin: 24px 0;
}

table {
  width: 100%;
  border-collapse: collapse;
  font-size: 14px;
}

th, td {
  text-align: left;
  padding: 12px 16px;
  border-bottom: 1px solid #e5e7eb;
}

th {
  background: #f9fafb;
  font-weight: 600;
  color: #374151;
}

td {
  color: #4b5563;
}

.status-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 500;
}

.status-badge.pending {
  background: #fef3c7;
  color: #92400e;
}

.status-badge.active {
  background: #d1fae5;
  color: #065f46;
}

.status-badge.closed {
  background: #f3f4f6;
  color: #6b7280;
}

@media (max-width: 1024px) {
  .docs-sidebar {
    display: none;
  }

  .docs-content {
    padding: 32px 24px;
  }
}

@media (max-width: 768px) {
  .navbar {
    padding: 16px 20px;
  }

  .nav-links {
    display: none;
  }

  .docs-content h1 {
    font-size: 28px;
  }
}
</style>

