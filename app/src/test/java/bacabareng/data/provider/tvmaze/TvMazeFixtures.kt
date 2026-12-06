package bacabareng.data.provider.tvmaze

/**
 * TVmaze-shaped fixtures, written from the field structure in
 * `docs/feature-expansion/04-provider-research.md` §8 — no live API call was made.
 * The first show follows TVmaze's own documented example (show 1, "Under the Dome").
 */
internal object TvMazeFixtures {

    val showOneJson: String = """
        {
          "id": 1,
          "url": "https://www.tvmaze.com/shows/1/under-the-dome",
          "name": "Under the Dome",
          "type": "Scripted",
          "language": "English",
          "genres": ["Drama", "Science-Fiction", "Thriller"],
          "status": "Ended",
          "runtime": 60,
          "averageRuntime": 60,
          "premiered": "2013-06-24",
          "ended": "2015-09-10",
          "officialSite": "http://www.cbs.com/shows/under-the-dome/",
          "schedule": {"time": "22:00", "days": ["Thursday"]},
          "rating": {"average": 6.5},
          "weight": 98,
          "network": {
            "id": 2,
            "name": "CBS",
            "country": {"name": "United States", "code": "US", "timezone": "America/New_York"}
          },
          "webChannel": null,
          "dvdCountry": null,
          "externals": {"tvrage": 25988, "thetvdb": 264492, "imdb": "tt1553656"},
          "image": {
            "medium": "https://static.tvmaze.com/uploads/images/medium_portrait/81/202627.jpg",
            "original": "https://static.tvmaze.com/uploads/images/original_untouched/81/202627.jpg"
          },
          "summary": "<p><b>Under the Dome</b> is the story of a small town sealed off by a dome.</p>",
          "updated": 1704792195,
          "_links": {"self": {"href": "https://api.tvmaze.com/shows/1"}}
        }
    """.trimIndent()

    val showTwoJson: String = """
        {
          "id": 2,
          "url": "https://www.tvmaze.com/shows/2/mystery-bay",
          "name": "Mystery Bay",
          "type": "Scripted",
          "language": "English",
          "genres": ["Mystery"],
          "status": "Running",
          "runtime": 45,
          "averageRuntime": 45,
          "premiered": "2024-03-01",
          "ended": null,
          "officialSite": null,
          "schedule": {"time": "21:00", "days": ["Friday"]},
          "rating": {"average": null},
          "weight": 10,
          "network": null,
          "webChannel": {
            "id": 1,
            "name": "StreamCo",
            "country": {"name": "United States", "code": "US", "timezone": "America/New_York"}
          },
          "externals": {"tvrage": null, "thetvdb": null, "imdb": null},
          "image": null,
          "summary": null,
          "updated": 1704792195,
          "_links": {"self": {"href": "https://api.tvmaze.com/shows/2"}}
        }
    """.trimIndent()

    val searchJson: String = """
        [
          {"score": 0.98, "show": $showOneJson},
          {"score": 0.71, "show": $showTwoJson}
        ]
    """.trimIndent()

    val episodesJson: String = """
        [
          {
            "id": 101,
            "url": "https://www.tvmaze.com/shows/1/episodes/101",
            "name": "Pilot",
            "season": 1,
            "number": 1,
            "type": "regular",
            "airdate": "2013-06-24",
            "airtime": "22:00",
            "airstamp": "2013-06-25T02:00:00+00:00",
            "runtime": 60,
            "rating": {"average": 7.1},
            "image": {
              "medium": "https://static.tvmaze.com/uploads/images/medium_landscape/101/101.jpg",
              "original": "https://static.tvmaze.com/uploads/images/original_untouched/101/101.jpg"
            },
            "summary": "<p>When the dome appears, chaos follows.</p>",
            "_links": {"self": {"href": "https://api.tvmaze.com/episodes/101"}}
          },
          {
            "id": 102,
            "url": "https://www.tvmaze.com/shows/1/episodes/102",
            "name": "The Fire",
            "season": 1,
            "number": 2,
            "type": "regular",
            "airdate": "2013-07-01",
            "airtime": "22:00",
            "airstamp": "2013-07-02T02:00:00+00:00",
            "runtime": 60,
            "rating": {"average": 6.9},
            "image": {
              "medium": "https://static.tvmaze.com/uploads/images/medium_landscape/102/102.jpg",
              "original": "https://static.tvmaze.com/uploads/images/original_untouched/102/102.jpg"
            },
            "summary": "<p>A fire breaks out in town.</p>",
            "_links": {"self": {"href": "https://api.tvmaze.com/episodes/102"}}
          },
          {
            "id": 199,
            "url": "https://www.tvmaze.com/shows/1/episodes/199",
            "name": "Behind the Dome",
            "season": 1,
            "number": 1,
            "type": "special",
            "airdate": "2013-06-20",
            "airtime": "21:00",
            "airstamp": null,
            "runtime": 30,
            "rating": {"average": null},
            "image": null,
            "summary": null,
            "_links": {"self": {"href": "https://api.tvmaze.com/episodes/199"}}
          }
        ]
    """.trimIndent()

    /** Two rows of show 1 plus one of show 2: a seasonal page must deduplicate to two shows. */
    val scheduleJson: String = """
        [
          {
            "id": 101,
            "name": "Pilot",
            "season": 1,
            "number": 1,
            "airdate": "2026-04-01",
            "_embedded": {"show": $showOneJson}
          },
          {
            "id": 102,
            "name": "The Fire",
            "season": 1,
            "number": 2,
            "airdate": "2026-04-01",
            "_embedded": {"show": $showOneJson}
          },
          {
            "id": 201,
            "name": "The Bay Wakes",
            "season": 1,
            "number": 1,
            "airdate": "2026-04-01",
            "_embedded": {"show": $showTwoJson}
          }
        ]
    """.trimIndent()

    /** Wrong types for the required fields: decoding must fail, not guess. */
    const val MALFORMED_JSON: String = """{"id": "not-a-number", "name": 42}"""
}
