# Kompiuterių komplektavimo ir užsakymų valdymo sistema

Pirkėjas pasirenka vieną tiekėją, susideda kompiuterį iš aštuonių dalių, tikrina suderinamumą ir biudžetą. Pasirinktą komplektaciją galima išsaugoti naršyklėje ir pateikti kaip surinkimo užsakymą. Tiekėjas tvarko savo katalogą, užsakymus, jų būsenas ir maitinimo galios rezervo nustatymą.

- [III etapo architektūros dokumentas](<docs/3 užduoties darbas.docx>)
- [Duomenų saugumo bandymo ataskaita ir pakartojimo žingsniai](docs/saugumo_bandymas)

## Paleidimas su Docker

Paleiskite „Docker Desktop“ arba „Docker Engine“ su „Docker Compose“. Komandas vykdykite projekto šaknyje, šalia `compose.yaml`. Pirmą kartą reikia interneto baziniams atvaizdams ir priklausomybėms atsisiųsti.

```sh
test -f .env || cp .env.example .env
```

Savo `.env` nustatykite `POSTGRES_DB`, `POSTGRES_USER` ir `POSTGRES_PASSWORD`. Compose naudoja šiuos duomenis PostgreSQL ir perduoda `DB_URL`, `DB_USER` bei `DB_PASSWORD` Spring Boot konteineriui. Pavyzdinis failas yra [`.env.example`](.env.example). Po paruošimo paleiskite sistemą viena komanda.

```sh
docker compose up -d --build
```

Palaukite, kol `docker compose logs backend` parodys `Started BackendApplication`. Sąsaja atsidaro [http://127.0.0.1:5180](http://127.0.0.1:5180), o [įmonių API](http://127.0.0.1:5180/api/companies) pasiekiamas per tą patį Nginx. Pirmą kartą Hibernate paruošia lenteles.

Į tuščią demonstracinę bazę vieną kartą įkelkite [pavyzdžius](demo-data.sql).

```sh
docker compose exec -T db sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < demo-data.sql
```

Sustabdymui naudokite `docker compose down`. Katalogai ir užsakymai saugomi PostgreSQL tome `postgres-data`.

### Demonstracinės paskyros

| Tiekėjas | Naudotojo vardas | Demonstracinis slaptažodis |
| --- | --- | --- |
| Baltic PC | `baltic.admin` | `BalticDemoAdm27` |
| Baltic PC | `baltic.employee` | `BalticDemoEmp27` |
| Nordic Systems | `nordic.admin` | `NordicDemoAdm27` |

Tiekėją pasirinkite šoniniame meniu ir spauskite „Tiekėjo valdymas“. Pirkėjo komplektavimo langas prieinamas viešai.

## Demonstravimas

1. Pasirinkite „Baltic PC“ ir į biudžeto lauką įveskite `1000`. Pasirinkite šias dalis.

   - Pagrindinė plokštė – `MSI PRO B760M-A DDR4` (150 €)
   - Procesorius – `Intel Core i5-12400F` (160 €)
   - RAM – `Kingston FURY Beast 16 GB` (50 €)
   - Vaizdo plokštė – `GeForce RTX 3060` (250 €)
   - SSD – `WD Blue SN580` (70 €)
   - Korpusas – `Corsair 4000D Airflow` (90 €)
   - Aušintuvas – `DeepCool AK400` (35 €)
   - Maitinimo blokas – `Demo 500 W` (75 €)

   Bendra kaina – 880 €, biudžeto likutis – 120 €. Esant 25 % galios rezervui, 500 W maitinimo bloko pakanka.
2. Išsaugokite komplektaciją. Lange „Išsaugotos komplektacijos“ spauskite „Užsakyti“, įveskite vardą ir demonstracinį el. paštą `pirkejas@example.test`. Sąsaja parodys užsakymo numerį.
3. Prisijunkite kaip `baltic.admin`. Aktyvių užsakymų lange spauskite „Priimti“, tada „Pažymėti kaip surinktą“. Surinktus ir atmestus užsakymus rasite skiltyje „Istorija“. El. laiško siuntimas demonstruojamas sąsajos pranešimais.
4. Lange „Nustatymai“ pakeiskite „Baltic PC“ rezervą iš 25 % į 40 %. Patikrinkite 500 W bloką pasirinkę tą patį procesorių ir vaizdo plokštę. „Baltic PC“ blokas iškrenta iš suderinamų, o „Nordic Systems“ jis lieka. Baigę bandymą nustatykite „Baltic PC“ rezervą atgal į 25 %.
5. Įmonių ir rolių atskyrimą patikrinkite pagal [Word dokumento](<docs/3 užduoties darbas.docx>) skyrių „Pakartojamas bandymas“.

## Testai

Backend testams reikia JDK 21 ir atskiros PostgreSQL 17 bazės. Iš projekto šaknies paleiskite `(cd backend && bash ./mvnw -version)` ir patikrinkite, ar Maven naudoja Java 21.

Jei testų konteineris dar nepaleistas, sukurkite jį.

```sh
docker run --rm -d --name kompiuteriu-test-db \
  -e POSTGRES_DB=kompiuteriai_test \
  -e POSTGRES_USER=kompiuteriai \
  -e POSTGRES_PASSWORD=kompiuteriai-test \
  -p 127.0.0.1:15432:5432 postgres:17
```

Patikrinkite, ar bazė priima prisijungimus. Jei dar nerodoma `accepting connections`, po kelių sekundžių pakartokite komandą.

```sh
docker exec kompiuteriu-test-db pg_isready -h 127.0.0.1 -U kompiuteriai -d kompiuteriai_test
```

Visiems 49 testams paleisti iš projekto šaknies nukopijuokite visą bloką.

```sh
(
  cd backend &&
  DB_URL='jdbc:postgresql://127.0.0.1:15432/kompiuteriai_test' \
  DB_USER=kompiuteriai \
  DB_PASSWORD=kompiuteriai-test \
  bash ./mvnw test
)
```

Norėdami pakartoti tik [ataskaitoje](docs/saugumo_bandymas) aprašytas 14 automatinių saugumo patikrų, iš projekto šaknies vykdykite visą šį bloką.

```sh
(
  cd backend &&
  DB_URL='jdbc:postgresql://127.0.0.1:15432/kompiuteriai_test' \
  DB_USER=kompiuteriai \
  DB_PASSWORD=kompiuteriai-test \
  bash ./mvnw '-Dtest=AssemblyOrderIntegrationTest#buyerCanOrderAndOnlyTheOwnerAdminCanDecide,CompanyApiSecurityTest' test
)
```

Baigę testus sustabdykite testų bazę su `docker stop kompiuteriu-test-db`.

## Kodo struktūra

- [Backend](backend/src/main/java/lt/kompiuteriai/backend) naudoja Java 21, Spring Boot, Spring Security, JPA ir PostgreSQL. `controller` priima HTTP užklausas, `service` vykdo taisykles, `repository` vykdo duomenų užklausas.
- [Frontend](frontend/src) naudoja React ir TypeScript. „Docker“ jį surenka su Node.js 24 ir pateikia per Nginx. Nginx persiunčia `/api/` į Spring Boot.
- [Compose konfigūracija](compose.yaml) aprašo tris konteinerius, duomenų tomą ir aplinkos kintamuosius.
