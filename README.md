# Inżynieria wymagań

Projekt: System optymalizacji zakupów wieloprzedmiotowych

Ogólny opis celu projektu i funkcjonalności:

1. Dane o cenach wielu produktów w różnych sklepach są przechowywane w pliku lub bazie danych. Dla każdego sklepu znany jest koszt dostawy koszyka poniżej określonej wartości; po osiągnięciu progu dostawa jest bezpłatna.
2. Klient wybiera produkty do koszyka. Produkty są pogrupowane w kategorie i można je wyszukiwać w katalogu. Ten sam produkt w różnych sklepach ma identyczną nazwę i kod (np. kod kreskowy).
3. System proponuje realizację zakupów minimalizującą łączny koszt produktów i dostaw ze wszystkich sklepów.
4. System jest dostępny przez przeglądarkę internetową lub jako aplikacja mobilna.

Funkcjonalność pomocnicza:
1. Edycja katalogu produktów i sklepów, w tym kosztów dostawy.
2. Wysłanie wyniku optymalizacji e-mailem, jeśli czas obliczeń przekracza konfigurowalny próg n sekund.

## Uruchomienie aplikacji

Wymagane: Java 17+, Maven 3.9+ oraz Node.js 20+ (npm).

1. Uruchom backend:

   ```bash
   cd backend
   mvn spring-boot:run
   ```

   API będzie dostępne pod `http://localhost:8080/api`. Dane są przechowywane w plikowej bazie H2 w katalogu `data` w głównym katalogu projektu, niezależnie od tego, czy backend uruchomiono z katalogu projektu, czy `backend`. Przy starcie backend uzupełnia katalog demonstracyjny do 30 produktów, 5 sklepów i 150 ofert, nie nadpisując istniejących danych.

2. W drugim terminalu uruchom frontend:

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

   Otwórz `http://localhost:5173`.

## Funkcje

- Wyszukiwanie produktów po nazwie i kodzie kreskowym oraz filtrowanie po kategorii.
- Koszyk z ilościami produktów i optymalizacja łącznego kosztu produktów oraz dostawy.
- Panel zarządzania produktami, sklepami, progami bezpłatnej dostawy i cenami ofert.
- Wynik pokazuje przydział produktów do sklepów, sumy częściowe i koszt dostawy.
- E-mail jest wysyłany tylko po przekroczeniu progu `OPTIMIZATION_EMAIL_THRESHOLD_SECONDS` (domyślnie 5 s) i po skonfigurowaniu SMTP przez zmienne `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME` i `MAIL_PASSWORD`.

## API

- `GET/POST /api/products`, `PUT/DELETE /api/products/{id}`
- `GET /api/categories`
- `GET/POST /api/shops`, `PUT/DELETE /api/shops/{id}`
- `GET/POST /api/offers`, `PUT/DELETE /api/offers/{id}`
- `POST /api/optimize` z JSON-em `{"items":[{"productId":1,"quantity":2}],"email":"adres@example.com"}`

Testy backendu uruchomisz poleceniem `cd backend && mvn test`; kompilację frontendu: `cd frontend && npm run build`.