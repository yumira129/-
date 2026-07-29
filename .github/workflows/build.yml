name: Build DontBots

on:
  push:
    branches: [ "**" ]
    tags: [ "v*" ]
  pull_request:
  workflow_dispatch:

permissions:
  contents: write

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
          cache: maven

      - name: Build with Maven
        run: mvn -B --no-transfer-progress clean package

      - name: Upload DontBots.jar
        uses: actions/upload-artifact@v4
        with:
          name: DontBots
          path: target/DontBots.jar
          if-no-files-found: error

      # Pushing a tag like v1.0.0 also publishes a downloadable release
      - name: Publish release
        if: startsWith(github.ref, 'refs/tags/v')
        uses: softprops/action-gh-release@v2
        with:
          files: target/DontBots.jar
          generate_release_notes: true
