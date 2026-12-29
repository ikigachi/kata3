<div align="center">
  <h1>Kata 3 · HTTP Client and JSON</h1>
  <p>
    <strong>External data processing with Java</strong><br>
    Read videogames from Internet Archive with HttpClient and export validated records and counts with Gson.
  </p>
  <p>
    <img src="https://img.shields.io/badge/Java-26-orange" alt="Java 26">
    <img src="https://img.shields.io/badge/Maven-3.9.16-red" alt="Maven 3.9.16">
    <img src="https://img.shields.io/badge/Gson-2.14.0-blueviolet" alt="Gson 2.14.0">
    <img src="https://img.shields.io/badge/JUnit-5.11.4-25A162" alt="JUnit 5.11.4">
  </p>
  <p>
    <a href="#compilation-and-execution">Quick start</a> ·
    <a href="#input-and-expected-output">Input and output</a> ·
    <a href="#video">Video demo</a> ·
    <a href="#verification">Tests</a>
  </p>
</div>

## Table of contents

| # | Section | # | Section |
| --- | --- | --- | --- |
| 1 | [Objective](#objective) | 6 | [Input and expected output](#input-and-expected-output) |
| 2 | [Compilation and execution](#compilation-and-execution) | 7 | [Verification](#verification) |
| 3 | [Request parameters](#request-parameters) | 8 | [Repetitions](#repetitions) |
| 4 | [Technologies](#technologies) | 9 | [Video](#video) |
| 5 | [Project Structure](#project-structure) | | |

## Objective

Request videogames from the Internet Archive search API, convert the returned dates to UTC years and save the valid records with a summary in `output.json`. Gson reads the API response and writes the result in UTF-8.

## Compilation and execution

From the repository root with JDK 26 and Maven 3.9.16, run:

```sh
mvn clean test
mvn exec:java
```

The first build may download dependencies. The tests use a local HTTP server on an available loopback port. The default application run requires access to Internet Archive.

## Request parameters

The default endpoint is [Internet Archive advanced search](https://archive.org/advancedsearch.php). The client sends a GET request with `Accept: application/json` and the following query parameters.

| Parameter | Value |
| --- | --- |
| `q` | `collection:softwarelibrary_msdos_games AND creator:* AND date:*` |
| `fl[]` | Repeated for `identifier`, `title`, `creator` and `date` |
| `rows` | 10 by default, must be positive |
| `page` | 1 |
| `output` | `json` |

To override the endpoint and the number of records, pass the base URL without a query or fragment, followed by the count. For example, to request three records:

```sh
mvn compile exec:java "-Dexec.args=https://archive.org/advancedsearch.php 3"
```

The connection timeout is 5 seconds and the request timeout is 15 seconds. The client checks for HTTP 200 before parsing the body. An unexpected status, a connection failure, a timeout and an invalid JSON response produce distinct messages. If reading or parsing the response fails, the previous output file stays untouched.

## Technologies

- JDK 26, including `java.net.http.HttpClient`.
- Maven 3.9.16, Gson 2.14.0 and JUnit Jupiter 5.11.4. See [pom.xml](pom.xml) for the build configuration.

## Project Structure

The base package is `software.ulpgc.katas`.

| Component | Responsibility |
| --- | --- |
| `Main` | Read arguments, configure the HTTP client, run the export and report the outcome. |
| `io/VideogameReader` | Provide the input records for a requested count. |
| `io/ArchiveVideogameReader` | Build and send the request and check the response status. |
| `io/ArchiveJson` | Use Gson to read `response.docs` and normalize external fields into `VideogameData` objects. |
| `service/VideogameTransformer` | Extract the UTC year, build valid `Videogame` records and calculate the counts. |
| `model/VideogameExport` | Keep a snapshot of the records together with their `Metadata`. |
| `io/JsonWriter` | Serialize the export to a file or output stream with Gson. |

## Input and expected output

An example response with one record:

```json
{
  "response": {
    "docs": [
      {
        "identifier": "game_one",
        "title": "Example Game",
        "creator": "Example Creator",
        "date": "2000-01-01T00:00:00Z"
      }
    ]
  }
}
```

The corresponding output:

```json
{
  "videogames": [
    {
      "identifier": "game_one",
      "name": "Example Game",
      "creator": "Example Creator",
      "year": 2000
    }
  ],
  "metadata": {
    "totalRecords": 1,
    "validRecords": 1,
    "discardedRecords": 0
  }
}
```

The input fields `title` and `creator` map to `name` and `creator`. The identifier, title and creator must contain text. For multiple creators, the reader joins nonblank names with a comma and a space. The date must be an ISO instant with a positive UTC year.

The counters describe the returned array, independent of the total number of matches on the server. An empty array is valid. An absent array or an empty HTTP body is an error. Invalid individual records are counted and skipped while valid records retain their original order.

## Verification

Run the following command from the project root for a reproducible check without querying the public API:

```sh
mvn test "-Dtest=ArchiveVideogameReaderTest"
```

The test server returns the [sample response](src/main/resources/videogames-example.json). The client requests JSON and writes to a temporary file. The test compares the result with [expected.json](src/test/resources/expected.json) by content. Of the three sample records, two are valid and one lacks a creator.

The full suite also checks HTTP 204, 404, 429 and 500, failure to connect, timeout, malformed JSON, missing fields, an empty collection, date conversion and preservation of an existing output after a failed request. The live catalog can change between runs.

## Repetitions

| Branch | Collection | Output |
| --- | --- | --- |
| `movie-version` | `feature_films` | Movie titles, creators and years |
| `book-version` | `internetarchivebooks` | Book titles, authors and years |
| `videogames-version` | `softwarelibrary_msdos_games` | Videogame names, creators and years |

This revision adapts the videogame example to the JSON search response.

## Video

[Watch the original walkthrough](https://youtu.be/6FDf0B_LG3M)

The recording covers the earlier CSV input version. The current HTTP and JSON flow is described and tested above.
