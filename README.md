# store (FullStack sample)

Small Java webapp demonstrating a servlet-based app and a simple in-memory Products API.

Key points

- Uses Jakarta Servlet API (package `jakarta.*`) and targets Tomcat 11 / Servlet 6.
- Java language level is set to `21` in `pom.xml` (any JDK 21+ should work).
- The project contains a simple `ProductServlet` at `/products` that implements CRUD against an in-memory list.

Quick start (build & deploy)

1. Ensure you have a JDK 21+ installed and `JAVA_HOME` set. Example (PowerShell):

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25'  # or your JDK 21+ path
[Environment]::SetEnvironmentVariable('JAVA_HOME', $env:JAVA_HOME, 'User')
java -version
```

2. Build the WAR with Maven:

```powershell
cd 'c:\Users\kumar\samir\Learning\FullStack\store'
mvn clean package -DskipTests
```

3. Deploy to Tomcat 11 (example path):

```powershell
Copy-Item '.\target\store.war' 'C:\apache-tomcat-11.0.14\webapps\'
& 'C:\apache-tomcat-11.0.14\bin\startup.bat'
```

4. Check logs while Tomcat starts (watch for deployment errors):

```powershell
Get-Content 'C:\apache-tomcat-11.0.14\logs\catalina.*.log' -Tail 200 -Wait
Get-Content 'C:\apache-tomcat-11.0.14\logs\localhost.*.log' -Tail 200 -Wait
```

API (examples)

Base path: `http://localhost:8080/store` (replace `store` with deployed context if different)

- List products (GET):

```powershell
Invoke-RestMethod -Method Get -Uri 'http://localhost:8080/store/products'
```

- Get product by id (GET):

```powershell
Invoke-RestMethod -Method Get -Uri 'http://localhost:8080/store/products/1'
```

- Create product (POST):

```powershell
Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/store/products' -Body '{"name":"New","price":12.5}' -ContentType 'application/json'
```

- Update product (PUT):

```powershell
Invoke-RestMethod -Method Put -Uri 'http://localhost:8080/store/products/1' -Body '{"price":19.99}' -ContentType 'application/json'
```

- Delete product (DELETE):

```powershell
Invoke-RestMethod -Method Delete -Uri 'http://localhost:8080/store/products/1'
```

Notes & troubleshooting

- If you see a 404 for servlet paths, confirm:
  - The WAR deployed to Tomcat's `webapps` and the context path (folder name) matches the URL.
  - Tomcat is version 11 (Jakarta) if the code uses `jakarta.*` imports. Otherwise use Tomcat 9 for `javax.*`-based apps.
  - `CATALINA_HOME` is set correctly when starting Tomcat via the startup scripts.

- If you accidentally committed `target/` build artifacts, they have been removed from the repository; use `.gitignore` to avoid tracking them.

Development suggestions

- For production-like JSON handling, add Jackson or JSON-B instead of the minimal ad-hoc parsing in `ProductServlet`.
- Consider replacing the in-memory store with a database for persistence.

Repository

This repository is connected to: https://github.com/sk-samir/FullStack
