# CampusCoffee POS Import

## Overview
The CampusCoffee POS Import project is a Spring Boot application designed to import points of sale (POS) data from OpenStreetMap (OSM) entries. This application provides a RESTful API for handling the import process and includes the necessary business logic to parse OSM XML data and map it to the POS entity.

## Project Structure
The project is organized as follows:

- **src/main/java/de/campuscoffee**: Contains the main application code.
  - **CampusCoffeeApplication.java**: The entry point of the Spring Boot application.
  - **controller**: Contains REST controllers for handling HTTP requests.
    - **PosImportController.java**: Manages the import of POS data.
  - **service**: Contains business logic for the application.
    - **PosImportService.java**: Handles the import process and data parsing.
  - **repository**: Contains data access interfaces.
    - **PosRepository.java**: Interface for accessing POS data in the database.
  - **model**: Contains entity classes.
    - **Pos.java**: Represents the POS entity.
  - **dto**: Contains Data Transfer Objects.
    - **PosDto.java**: DTO for transferring POS data.
  - **osm**: Contains classes for handling OSM data.
    - **OsmParser.java**: Parses OSM XML data.
    - **OsmImportMapper.java**: Maps parsed OSM data to POS entities.

- **src/main/resources**: Contains application resources.
  - **application.yml**: Configuration settings for the application.
  - **data**: Contains sample data files.
    - **sample-osm.xml**: Sample OSM XML file for testing.

- **src/test/java/de/campuscoffee**: Contains unit tests for the application.
  - **PosImportServiceTest.java**: Tests for the PosImportService class.

- **pom.xml**: Maven configuration file for managing dependencies and build settings.

- **mvnw**: Maven wrapper script for building the project.

- **mvnw.cmd**: Windows version of the Maven wrapper script.

- **.mvn/wrapper/maven-wrapper.jar**: Maven wrapper JAR file.

- **.gitignore**: Specifies files to be ignored by Git.

## Setup Instructions
1. **Clone the Repository**: Clone this repository to your local machine.
2. **Build the Project**: Navigate to the project directory and run the following command to build the project:
   ```
   ./mvnw clean install
   ```
   or for Windows:
   ```
   mvnw.cmd clean install
   ```
3. **Run the Application**: Start the application using the following command:
   ```
   ./mvnw spring-boot:run
   ```
   or for Windows:
   ```
   mvnw.cmd spring-boot:run
   ```

## Usage
Once the application is running, you can access the REST API endpoints for importing POS data. Refer to the API documentation for specific endpoints and request formats.

## Contributing
Contributions to the project are welcome. Please fork the repository and submit a pull request with your changes.

## License
This project is licensed under the MIT License. See the LICENSE file for more details.