# Sumedha Suresh — Engineering Portfolio

This repository contains a static engineering portfolio and source code for networking projects completed as coursework. The portfolio uses plain HTML and CSS, with standard links so project pages are readable to people and crawlers.

## View locally

Open `index.html` in a browser. The case studies are in `projects/*.html`; project source and per-project build notes are in the matching subdirectories.

## Run the tests

With JDK 21, run `./tests/run-all.sh` from the repository root. It uses `javac` when available, otherwise the compiler module included with the JDK. It compiles each harness into a temporary directory and removes those build files when it finishes.

The five test harnesses passed in the current workspace on OpenJDK 21.0.13. Each project README describes the covered cases and test limitations.

## Repository structure

- `index.html`, `styles.css` — portfolio landing page and styling.
- `projects/reliable-udp.html` — reliable UDP sender case study.
- `projects/link-state-routing.html` — link-state routing case study.
- `projects/metered-gateway.html` — metered gateway case study.
- `projects/edge-policy.html` — edge security policy case study.
- `projects/<project-name>/` — source files, README, and tests for each project.
- `tests/run-all.sh` — compiles and runs all five project test harnesses.

## GitHub Pages

The static site can be published from this repository with GitHub Pages. In the repository settings, select the main branch and the root folder as the Pages source. The public Pages URL will be shown in the repository settings after publication.

## Attribution and verification

Course materials are included with instructor permission. Project READMEs identify provided scaffolding where the uploaded source documents that boundary. Each project contains a small test harness; the root test runner compiles and executes all five. The case studies state what those tests cover and what they do not cover.
