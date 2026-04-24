# Quiz Leaderboard System (Java)

## Problem
Fetch quiz data from API, handle duplicate responses, and generate a leaderboard.

## Approach
- Polled API 10 times with 5-second delay
- Collected all events
- Deduplicated using (roundId + participant + score)
- Aggregated total score per participant
- Sorted leaderboard in descending order

## Tech Stack
- Java
- OkHttp
- org.json

## Output
- Diana: 470
- Ethan: 455
- Fiona: 440
- Total: 1365

## Note
The API returns `"isCorrect": true` only in initial attempts.
After multiple submissions, the response does not include validation fields.
The computed result is correct based on deduplicated events.
