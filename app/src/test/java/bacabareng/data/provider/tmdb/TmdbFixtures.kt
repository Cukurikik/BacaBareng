package bacabareng.data.provider.tmdb

/**
 * TMDB-shaped fixtures, written from the field structure in
 * `docs/feature-expansion/04-provider-research.md` §7 — no live API call was made.
 * Titles are fictional; the shapes (search page, TV details with
 * `external_ids`, season, watch/providers) follow TMDB's documented v3 fields.
 */
internal object TmdbFixtures {

    val searchJson: String = """
        {
          "page": 1,
          "results": [
            {
              "id": 12345,
              "name": "Harbor Lights",
              "original_name": "Harbor Lights",
              "overview": "A lighthouse keeper watches the town change.",
              "poster_path": "/poster123.jpg",
              "backdrop_path": "/backdrop123.jpg",
              "first_air_date": "2021-03-05",
              "genre_ids": [18, 9648],
              "origin_country": ["KR"],
              "original_language": "ko",
              "popularity": 42.7,
              "vote_average": 8.2,
              "vote_count": 314
            },
            {
              "id": 67890,
              "name": "Mystery Bay",
              "original_name": "Mystery Bay",
              "overview": "",
              "poster_path": null,
              "backdrop_path": null,
              "first_air_date": "",
              "genre_ids": [999999],
              "origin_country": [],
              "original_language": "en",
              "popularity": 1.1,
              "vote_average": 7.5,
              "vote_count": 0
            }
          ],
          "total_pages": 2,
          "total_results": 3
        }
    """.trimIndent()

    val showJson: String = """
        {
          "id": 12345,
          "name": "Harbor Lights",
          "original_name": "Harbor Lights",
          "overview": "A lighthouse keeper watches the town change.",
          "poster_path": "/poster123.jpg",
          "backdrop_path": "/backdrop123.jpg",
          "first_air_date": "2021-03-05",
          "last_air_date": "2023-11-20",
          "status": "Ended",
          "genres": [{"id": 18, "name": "Drama"}, {"id": 9648, "name": "Mystery"}],
          "origin_country": ["KR"],
          "original_language": "ko",
          "networks": [{"name": "Harbor TV"}],
          "episode_run_time": [60],
          "number_of_seasons": 2,
          "number_of_episodes": 5,
          "vote_average": 8.2,
          "vote_count": 314,
          "homepage": "https://example.com/harbor-lights",
          "seasons": [
            {"season_number": 0, "episode_count": 1, "name": "Specials", "air_date": "2022-01-01", "poster_path": null},
            {"season_number": 1, "episode_count": 2, "name": "Season 1", "air_date": "2021-03-05", "poster_path": "/s1.jpg"},
            {"season_number": 2, "episode_count": 2, "name": "Season 2", "air_date": "2023-10-02", "poster_path": "/s2.jpg"}
          ],
          "external_ids": {"imdb_id": "tt1234567", "tvdb_id": 424242}
        }
    """.trimIndent()

    val seasonZeroJson: String = """
        {
          "id": 9000,
          "name": "Specials",
          "season_number": 0,
          "episodes": [
            {
              "id": 555,
              "name": "Behind the Light",
              "episode_number": 1,
              "season_number": 0,
              "overview": "A look behind the scenes.",
              "air_date": "2022-01-01",
              "runtime": 45,
              "still_path": "/still555.jpg",
              "vote_average": 7.0
            }
          ]
        }
    """.trimIndent()

    val seasonOneJson: String = """
        {
          "id": 9001,
          "name": "Season 1",
          "season_number": 1,
          "episodes": [
            {
              "id": 101,
              "name": "First Light",
              "episode_number": 1,
              "season_number": 1,
              "overview": "The keeper arrives.",
              "air_date": "2021-03-05",
              "runtime": 60,
              "still_path": "/still101.jpg",
              "vote_average": 8.5
            },
            {
              "id": 102,
              "name": "Low Tide",
              "episode_number": 2,
              "season_number": 1,
              "overview": null,
              "air_date": null,
              "runtime": null,
              "still_path": null,
              "vote_average": null
            }
          ]
        }
    """.trimIndent()

    val seasonTwoJson: String = """
        {
          "id": 9002,
          "name": "Season 2",
          "season_number": 2,
          "episodes": [
            {
              "id": 201,
              "name": "Return",
              "episode_number": 1,
              "season_number": 2,
              "overview": "Two years later.",
              "air_date": "2023-10-02",
              "runtime": 55,
              "still_path": "/still201.jpg",
              "vote_average": 8.0
            },
            {
              "id": 202,
              "name": "High Water",
              "episode_number": 2,
              "season_number": 2,
              "overview": "The storm comes.",
              "air_date": "2023-10-09",
              "runtime": 58,
              "still_path": "/still202.jpg",
              "vote_average": 8.1
            }
          ]
        }
    """.trimIndent()

    val watchProvidersJson: String = """
        {
          "id": 12345,
          "results": {
            "ID": {
              "link": "https://www.themoviedb.org/tv/12345-harbor-lights/watch?locale=ID",
              "flatrate": [{"provider_name": "StreamID", "logo_path": "/logo-streamid.jpg"}]
            },
            "US": {
              "link": "https://www.themoviedb.org/tv/12345-harbor-lights/watch?locale=US",
              "rent": [{"provider_name": "RentBox", "logo_path": "/logo-rentbox.jpg"}]
            }
          }
        }
    """.trimIndent()

    val watchProvidersEmptyJson: String = """
        {
          "id": 12345,
          "results": {}
        }
    """.trimIndent()

    const val MALFORMED_JSON = "{not json"
}
