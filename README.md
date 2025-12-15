# urban-dash-racer (minimal)

This repository is a minimal Maven Java project configured to target Java 21.

Build and run using the included Maven Wrapper (Windows):

```powershell
\.mvn\wrapper\download-wrapper.ps1    # (only if .mvn/wrapper/maven-wrapper.jar is missing)
.\mvnw.cmd -v
.\mvnw.cmd -B clean package
.\mvnw.cmd -Dexec.mainClass=com.urbandash.UrbanDashRacer exec:java
```

Or with a system Maven installation:

```powershell
#mvn -v
#mvn -B clean package
#mvn -Dexec.mainClass=com.urbandash.UrbanDashRacer exec:java
```

Note: The project currently uses a simple `UrbanDashRacer` class that prints a greeting. Replace or extend it with your application code.