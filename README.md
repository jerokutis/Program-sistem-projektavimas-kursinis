# Kompiuterių komplektavimo ir užsakymų valdymo sistema

Pirkėjas pasirenka vieną tiekėją, susideda kompiuterį iš aštuonių dalių, tikrina suderinamumą ir biudžetą. Pasirinktą komplektaciją galima išsaugoti naršyklėje ir pateikti kaip surinkimo užsakymą. Tiekėjas tvarko savo katalogą, užsakymus, jų būsenas ir maitinimo galios rezervo nustatymą.

- [III etapo architektūros dokumentas ir saugumo bandymas](<docs/3 užduoties darbas.docx>)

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

1. Rinkitės „Baltic PC“. Įveskite 1000 € biudžetą ir pasirinkite visas aštuonias demonstracines dalis. Su pradiniu 25 % galios rezervu jų kaina yra 880 €, biudžeto likutis – 120 €, o 500 W blokas tinka.
2. Išsaugokite komplektaciją. Lange „Išsaugotos komplektacijos“ spauskite „Užsakyti“, įveskite vardą ir demonstracinį el. paštą `pirkejas@example.test`. Sąsaja parodys užsakymo numerį.
3. Prisijunkite kaip `baltic.admin`. Aktyvių užsakymų lange spauskite „Priimti“, tada „Pažymėti kaip surinktą“. Surinktus ir atmestus užsakymus rasite skiltyje „Istorija“. El. laiško siuntimas demonstruojamas sąsajos pranešimais.
4. Lange „Nustatymai“ pakeiskite „Baltic PC“ rezervą iš 25 % į 40 %. Patikrinkite 500 W bloką pasirinkę tą patį procesorių ir vaizdo plokštę. „Baltic PC“ blokas iškrenta iš suderinamų, o „Nordic Systems“ jis lieka. Baigę bandymą nustatykite „Baltic PC“ rezervą atgal į 25 %.
5. Įmonių ir rolių atskyrimą patikrinkite pagal [Word dokumento](<docs/3 užduoties darbas.docx>) skyrių „Pakartojamas bandymas“.

## Testai

Backend testams reikia JDK 21 ir atskiros PostgreSQL 17 bazės. Maven 3.10.0 paleidžia projekto `mvnw`. Jei testų bazę norite paleisti per „Docker“, naudokite atskirą konteinerį.

```sh
docker run --rm -d --name kompiuteriu-test-db \
  -e POSTGRES_DB=kompiuteriai_test \
  -e POSTGRES_USER=kompiuteriai \
  -e POSTGRES_PASSWORD=kompiuteriai-test \
  -p 127.0.0.1:15432:5432 postgres:17
docker exec kompiuteriu-test-db pg_isready -h 127.0.0.1 -U kompiuteriai -d kompiuteriai_test
```

Kai bazė priima užklausas, nustatykite testų prisijungimo duomenis ir paleiskite visus testus.

```sh
export DB_URL='jdbc:postgresql://127.0.0.1:15432/kompiuteriai_test'
export DB_USER='kompiuteriai'
export DB_PASSWORD='kompiuteriai-test'
(cd backend && bash ./mvnw test)
docker stop kompiuteriu-test-db
```

Saugumo bandymo klasei paleisti vietoje `bash ./mvnw test` naudokite `bash ./mvnw -Dtest=AssemblyOrderIntegrationTest test`, kol testų bazė veikia. `CompatibilityServiceTest` ir `BuildEvaluationServiceTest` tikrina komplektavimo taisykles ir biudžetą. `CompanyIsolationTest` ir `CompanyApiSecurityTest` tikrina katalogo izoliavimą ir prieigą, o `AssemblyOrderIntegrationTest` – užsakymo pateikimą, įmonės reikalavimus, teises ir užbaigimą.

## Kodo struktūra

- [Backend](backend/src/main/java/lt/kompiuteriai/backend) naudoja Java 21, Spring Boot, Spring Security, JPA ir PostgreSQL. `controller` priima HTTP užklausas, `service` vykdo taisykles, `repository` vykdo duomenų užklausas.
- [Frontend](frontend/src) naudoja React ir TypeScript. „Docker“ jį surenka su Node.js 24 ir pateikia per Nginx. Nginx persiunčia `/api/` į Spring Boot.
- [Compose konfigūracija](compose.yaml) aprašo tris konteinerius, duomenų tomą ir aplinkos kintamuosius.
