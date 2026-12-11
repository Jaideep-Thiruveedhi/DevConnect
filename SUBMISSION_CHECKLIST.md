# DevConnect Lab 01 — Group B Submission Checklist

- [x] **Build and tests:** I ran `./mvnw.cmd clean test`. It passed with **3 tests run, 0 failures, and 0 errors**.
- [x] **Application startup:** I ran `./mvnw.cmd spring-boot:run` with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` supplied through environment variables. The application started successfully against my configured PostgreSQL database.
- [x] **Live API checks:** I ran `npx --yes newman run DevConnect.postman_collection.json --env-var baseUrl=http://localhost:8080 --env-var runId=$runId`. Newman executed **18 requests and 20 assertions with 0 failures**. These checks covered POST returning 201, GET/PUT/PATCH returning 200, unknown developer ID returning 404, duplicate email returning 409, `NoSuchSkill` returning `[]`, and a city-only PATCH preserving the developer's name and email.
- [x] **Restart persistence:** I stopped the app, started it again with `./mvnw.cmd spring-boot:run`, and ran `Invoke-RestMethod` for `http://localhost:8080/api/v1/developers/1` and `http://localhost:8080/api/v1/projects/1`. Both returned **200**, and the complete developer and project JSON matched the data saved before the restart.
