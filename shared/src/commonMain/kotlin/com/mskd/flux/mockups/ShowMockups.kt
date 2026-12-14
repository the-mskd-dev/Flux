package com.mskd.flux.mockups

import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Genre
import com.mskd.flux.core.model.artwork.Season
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.core.model.files.FileSource
import com.mskd.flux.core.model.files.UserFile
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlin.time.Duration.Companion.minutes

object ShowMockups {

    val narutoShippudenArtwork = Artwork(
        id = 31910L,
        title = "Naruto Shippūden",
        description = "After 2 and a half years Naruto finally returns to his village of Konoha, and sets about putting his ambitions to work. It will not be easy though as he has amassed a few more dangerous enemies, in the likes of the shinobi organization; Akatsuki.",
        imagePath = "/kV27j3Nz4d5z8u6mN3EJw9RiLg2.jpg",
        bannerPath = "/z0YhJvomqedHF85bplUJEotkN5l.jpg",
        type = ContentType.SHOW,
        genreIds = persistentListOf(16, 10759, 10765),
        logoPath = "/qopvxH4C4YIoeJWss0EVLv13rgW.png",
    )

    val narutoShippudenSeason1 = Season(
        id = 43373L,
        artworkId = 31910L,
        title = "S1 • Kazekage Rescue",
        description = "Naruto Uzumaki is back! After two and a half years of training on the road with Jiraiya of the Sannin, Naruto is back in the Village Hidden in the Leaves and he's ready to show off his new skills. He and Sakura team up to take on their old master Kakashi, who's pretty impressed with their progress. They'll have plenty of opportunity to put it into action when news arrives from the Sand Village that Gaara, Naruto's former rival and now Kazekage of the Sand, has been kidnapped! And the culprits are the very same group who are after Naruto - the Akatsuki!",
        imagePath = "/cZVmDRYOPjGRpcmXBwH7RULiS4v.jpg",
        season = 1,
    )

    val narutoShippudenS1E1 = Episode(
        id = 761472L,
        number = 1,
        season = 1,
        imagePath = "/lFg0YnHI7sJkPSv38a8ctE96sqr.jpg",
        artworkId = 31910L,
        title = "Homecoming",
        releaseDateString = "2007-02-15",
        description = "A figure passes through the gates. It's an older Naruto, who has returned from a long training journey with Jiraiya. Naruto Uzumaki is back!",
        voteAverage = 8.1f,
        voteCount = 14,
        duration = 23.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "naruto_shippuden_S01E01.mkv",
            addedDateTime = 0L,
            path = "path/naruto_shippuden_S01E01.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val narutoShippudenS1E2 = Episode(
        id = 761474L,
        number = 2,
        season = 1,
        imagePath = "/A9cFPkHjWoipVwyvk1W8Oj601n0.jpg",
        artworkId = 31910L,
        title = "The Akatsuki Makes Its Move",
        releaseDateString = "2007-02-15",
        description = "Naruto and Sakura team up and challenge Kakashi to a survival challenge to show off their progress.",
        voteAverage = 8.0f,
        voteCount = 11,
        duration = 23.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "naruto_shippuden_S01E02.mkv",
            addedDateTime = 0L,
            path = "path/naruto_shippuden_S01E02.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val narutoShippudenS1E3 = Episode(
        id = 761473L,
        number = 3,
        season = 1,
        imagePath = "/3ZhyOj5btCsLximupjKCBvNgNnd.jpg",
        artworkId = 31910L,
        title = "The Results of Training",
        releaseDateString = "2007-02-22",
        description = "Naruto’s and Sakura’s combined skills force Kakashi to use his Sharingan right off the bat. Naruto masterfully unleashes his jutsu one after another.",
        voteAverage = 7.9f,
        voteCount = 11,
        duration = 23.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "naruto_shippuden_S01E03.mkv",
            addedDateTime = 0L,
            path = "path/naruto_shippuden_S01E03.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val narutoShippudenS1E4 = Episode(
        id = 761475L,
        number = 4,
        season = 1,
        imagePath = "/qiYNA4LdqhBZbM0kBqBv5MASvVs.jpg",
        artworkId = 31910L,
        title = "The Jinchuriki of the Sand",
        releaseDateString = "2007-03-01",
        description = "Gaara is quick to detect Deidara’s presence, and an aerial battle ensues with Deidara on his giant bird and Gaara atop sand.",
        voteAverage = 8.8f,
        voteCount = 11,
        duration = 23.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "naruto_shippuden_S01E04.mkv",
            addedDateTime = 0L,
            path = "path/naruto_shippuden_S01E04.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val narutoShippudenS1E5 = Episode(
        id = 761476L,
        number = 5,
        season = 1,
        imagePath = "/vxaK3b4JLtz44ApG7xp7xrCtdoS.jpg",
        artworkId = 31910L,
        title = "The Kazekage Stands Tall",
        releaseDateString = "2007-03-15",
        description = "Naruto and Sakura defeat Kakashi in the survival challenge. Tsunade assigns them to a three-man squad led by Kakashi, who tells them they are now his equals.",
        voteAverage = 8.6f,
        voteCount = 10,
        duration = 23.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "naruto_shippuden_S01E05.mkv",
            addedDateTime = 0L,
            path = "path/naruto_shippuden_S01E05.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val narutoShippudenSeason2 = Season(
        id = 43374L,
        artworkId = 31910L,
        title = "S2 • Long-Awaited Reunion",
        description = "In the midst of its spying mission, Team Kakashi is suddenly confronted with the Leaf Village's sworn enemy, Orochimaru. Naruto challenges him, and during their battle, his anger brings forth the power of the Nine-Tailed Fox. Naruto will never give up his determination to find Sasuke and bring him home, but in his rage he risks losing all awareness of himself and hurting those he cares for the most.",
        imagePath = "/tq4UidtV47OkUbx8fIxMFlK3dAA.jpg",
        season = 2,
    )

    val narutoShippudenS2E33 = Episode(
        id = 761504L,
        number = 33,
        season = 2,
        imagePath = "/97O9irZPuV08ZLPQIPea434UG6R.jpg",
        artworkId = 31910L,
        title = "The New Target",
        releaseDateString = "2007-11-08",
        description = "Teams Kakashi and Guy return home to Konoha. As Kakashi rests in the infirmary, Sakura tells Tsunade about the information Sasori gave her as a reward for defeating him. Sasori had a meeting scheduled with a spy from within Orochimaru's ranks in 10 days. 4 days have passed since Sakura received this information, and now Naruto and Sakura need to recruit a new team member to go and investigate. As Naruto searches Konoha for a willing recruit, he meets some of his old friends. Just as Choji agrees to help, Shikamaru, Choji, and Naruto are attacked by a Konoha shinobi unknown to them, Sai.",
        voteAverage = 7.7f,
        voteCount = 6,
        duration = 23.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "naruto_shippuden_S02E33.mkv",
            addedDateTime = 0L,
            path = "path/naruto_shippuden_S02E33.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val narutoShippudenS2E34 = Episode(
        id = 761505L,
        number = 34,
        season = 2,
        imagePath = "/pfno022tcGELshUKfakUYfpUXHj.jpg",
        artworkId = 31910L,
        title = "Formation! New Team Kakashi",
        releaseDateString = "2007-11-15",
        description = "Naruto, Choji and Shikamaru attempt to capture and interrogate Sai, but Sai withdraws after insulting Naruto. Shortly afterward, Ino appears. Concerned that the demon fox could fall into Akatsuki hands, the village elders challenge Tsunade's plan to send Naruto out of the village without the still bedridden Kakashi. Tsunade promises to protect Konoha with her own life if Naruto is captured, but is still forced to compromise with Danzo by adding Sai to Team Kakashi. She also temporarily replaces Kakashi with ANBU member Yamato and warns him to keep an eye on Sai. Naruto and Sakura finally meet their new team members, and Naruto is immediately angered upon Sai's appearance.",
        voteAverage = 7.3f,
        voteCount = 6,
        duration = 23.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "naruto_shippuden_S02E34.mkv",
            addedDateTime = 0L,
            path = "path/naruto_shippuden_S02E34.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val narutoShippudenS2E35 = Episode(
        id = 761506L,
        number = 35,
        season = 2,
        imagePath = "/97O9irZPuV08ZLPQIPea434UG6R.jpg",
        artworkId = 31910L,
        title = "An Unneeded Addition",
        releaseDateString = "2007-11-22",
        description = "Yamato takes temporary leadership of Team Kakashi while Sai insults both Naruto and Sakura. While preparing to set off, Sai receives an envelope from a Root shinobi containing secret orders from Danzo, and Sakura consults with Tsunade. Jiraiya then meets with Tsunade and Yamato in Kakashi's hospital room to brief Yamato on the demon fox within Naruto, detailing the \"demon fox's cloak\", and revealing a scar he got from Naruto when the fourth tail formed. Finally the new Team Kakashi set off on their new mission, to intercept an Akatsuki spy and gather information about Sasuke.",
        voteAverage = 7.2f,
        voteCount = 6,
        duration = 23.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "naruto_shippuden_S02E35.mkv",
            addedDateTime = 0L,
            path = "path/naruto_shippuden_S02E35.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val narutoShippudenSeason3 = Season(
        id = 43375L,
        artworkId = 31910L,
        title = "S3 • Guardian Shinobi Twelve",
        description = "Defeated by Sasuke, Naruto returns to the hidden Leaf Village to start a new training program with Kakashi and Yamato. Naruto learns that he has Wind-style chakra. Meanwhile, a group of four mysterious people attacks a village in the countryside of the Fire Country. Who are they and what exactly do they want from the Leaf Village ninja?",
        imagePath = "/nRk4DOpHKEoyhpGKw8GjYNIt56m.jpg",
        season = 3,
    )

    val narutoShippudenS3E54 = Episode(
        id = 761526L,
        number = 54,
        season = 3,
        imagePath = "/idGgNw7PluhW3ZVwAYTBNwAoNrv.jpg",
        artworkId = 31910L,
        title = "Nightmare",
        releaseDateString = "2008-04-03",
        description = "Naruto's been having nightmares about the release of the Nine-Tail's power. Afterward, Kakashi informs Naruto that he has special training for him that will make him strong quickly. They are cut off by Team 10, who have also come to visit. Sai lunches with them and, trying to make friends by using nicknames, angers Sakura by calling Ino \"gorgeous\" after concluding that women do not like to hear how they really are.",
        voteAverage = 6.8f,
        voteCount = 8,
        duration = 23.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "naruto_shippuden_S03E54.mkv",
            addedDateTime = 0L,
            path = "path/naruto_shippuden_S03E54.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val narutoShippudenS3E55 = Episode(
        id = 761525L,
        number = 55,
        season = 3,
        imagePath = "/ggFFr4J0BqbFC4gAJFYQdFul7P3.jpg",
        artworkId = 31910L,
        title = "Wind",
        releaseDateString = "2008-04-17",
        description = "Kakashi is released from the hospital and begins Naruto's training program. Naruto learns that he has Wind-style chakra. Yamato helps by setting up the training field with his special jutsu. Naruto also learns that he can use his Multi Shadow Clone jutsu to speed up his training, since whatever the clones learn, the original user learns upon the clone's dispersal. Naruto and his mass of clones each take a leaf and attempt to slice it in half with wind chakra as the first step to creating his new jutsu.",
        voteAverage = 6.6f,
        voteCount = 7,
        duration = 23.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "naruto_shippuden_S03E55.mkv",
            addedDateTime = 0L,
            path = "path/naruto_shippuden_S03E55.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val narutoShippudenS3E56 = Episode(
        id = 761527L,
        number = 56,
        season = 3,
        imagePath = "/1vX2ZCv9aENT1HCOeBR4QTBLyOp.jpg",
        artworkId = 31910L,
        title = "Writhe",
        releaseDateString = "2008-04-24",
        description = "Naruto and his clones continue to work on chakra nature manipulation by slicing leaves. After some struggling, Naruto approaches Asuma, who is also a wind type, for advice, after which Asuma gives Naruto's clone a few pointers. Naruto is subsequently able to slice a leaf in half. Asuma and Yamato head out with their teams on new missions. It is revealed that Asuma is the Third Hokage's son and that he is in a relationship with Kurenai. Meanwhile, on a hill overlooking a burnt village, four cloaked figures discuss the awakening of the Fire Country by eliminating the Leaf Village.",
        voteAverage = 6.4f,
        voteCount = 7,
        duration = 23.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "naruto_shippuden_S03E56.mkv",
            addedDateTime = 0L,
            path = "path/naruto_shippuden_S03E56.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val narutoSeasons = listOf(narutoShippudenSeason1, narutoShippudenSeason2, narutoShippudenSeason3)

    val narutoEpisodes = listOf(narutoShippudenS1E1, narutoShippudenS1E2, narutoShippudenS1E3, narutoShippudenS1E4, narutoShippudenS1E5, narutoShippudenS2E33, narutoShippudenS2E34, narutoShippudenS2E35, narutoShippudenS3E54, narutoShippudenS3E55, narutoShippudenS3E56)

    val narutoEpisodesWithStatus = listOf(
        narutoShippudenS1E1.copy(status = Status.WATCHED),
        narutoShippudenS1E2.copy(status = Status.WATCHED),
        narutoShippudenS1E3.copy(status = Status.IS_WATCHING, currentTime = 13.minutes.inWholeMilliseconds),
        narutoShippudenS1E4,
        narutoShippudenS1E5,
        narutoShippudenS2E33,
        narutoShippudenS2E34,
        narutoShippudenS2E35,
        narutoShippudenS3E54,
        narutoShippudenS3E55,
        narutoShippudenS3E56,
    )

    val fullNarutoShippuden = FullArtwork.FullShow(
        artwork = narutoShippudenArtwork,
        seasons = narutoSeasons.toImmutableList(),
        episodes = narutoEpisodes.toImmutableList(),
        genres = persistentListOf(
            Genre(id = 16, name = "Animation"),
            Genre(id = 10759, name = "Action & Adventure"),
            Genre(id = 10765, name = "Sci-Fi & Fantasy"),
        ).toImmutableList(),
    )

    val haikyuArtwork = Artwork(
        id = 60863L,
        title = "Haikyu!!",
        description = "Inspired by a small-statured pro volleyball player, Hinata creates a volleyball team in his last year of middle school. Unfortunately the team is matched up against the \"King of the Court\" Tobio Kageyama’s team in their first tournament and inevitably lose. After the crushing defeat, Hinata vows to surpass Kageyama After entering high school, Hinata joins the volleyball team only to find that Tobio has also joined.",
        imagePath = "/8WEr48swcqe89Zsy5sdrGCASlIg.jpg",
        bannerPath = "/zr1MDQCPVB5uJEHxiO6Tukn4OjH.jpg",
        type = ContentType.SHOW,
        genreIds = persistentListOf(16, 35, 18),
        logoPath = "/p5FxSYg0sOqnOQqfT8LLFxDyfI6.png",
    )

    val haikyuSeason1 = Season(
        id = 60937L,
        artworkId = 60863L,
        title = "Season 1",
        description = "Two boys who were bitter volleyball rivals in middle school join forces on their high school team to take on other schools with a vengeance.",
        imagePath = "/1Rfa9o5H6ZlXzbDVNlw4jULdXpi.jpg",
        season = 1,
    )

    val haikyuS1E1 = Episode(
        id = 986240L,
        number = 1,
        season = 1,
        imagePath = "/uXQBduC3R6xRrmJY0QpR7UqHqtQ.jpg",
        artworkId = 60863L,
        title = "The End & The Beginning",
        releaseDateString = "2014-04-06",
        description = "Shouyou Hinata is enamored with volleyball; he is in the 3rd year of middle-school, and will not be discouraged by the fact that he has no teammates to play with. He finally scrapes together a team to enter his first and last official tournament.",
        voteAverage = 8.2f,
        voteCount = 32,
        duration = 24.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "haikyu_S01E01.mkv",
            addedDateTime = 0L,
            path = "path/haikyu_S01E01.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val fullHaikyu = FullArtwork.FullShow(
        artwork = haikyuArtwork,
        seasons = listOf(haikyuSeason1).toImmutableList(),
        episodes = listOf(haikyuS1E1).toImmutableList(),
        genres = persistentListOf(
            Genre(id = 16, name = "Animation"),
            Genre(id = 35, name = "Comedy"),
            Genre(id = 18, name = "Drama"),
        ).toImmutableList(),
    )

    val dexterArtwork = Artwork(
        id = 1405L,
        title = "Dexter",
        description = "Dexter Morgan, a blood spatter pattern analyst for the Miami Metro Police also leads a secret life as a serial killer, hunting down criminals who have slipped through the cracks of justice.",
        imagePath = "/i8ORB1biusVy703lGxUi5Rle6zA.jpg",
        bannerPath = "/nS5ZSmrX92lu1GYAlXZye1mkDfd.jpg",
        type = ContentType.SHOW,
        genreIds = persistentListOf(80, 18, 9648),
        logoPath = "/rwjo9lVSmBJkZtHgyNfsYMHYBL4.png",
    )

    val dexterSeason1 = Season(
        id = 59499L,
        artworkId = 1405L,
        title = "Season 1",
        description = "By day, mild-mannered Dexter is a blood-spatter analyst for the Miami police. But at night, he is a serial killer who only targets other murderers.",
        imagePath = "/rmhoMEHK3ZP2EAXX2VpxuKpW3Bf.jpg",
        season = 1,
    )

    val dexterS1E1 = Episode(
        id = 953083L,
        number = 1,
        season = 1,
        imagePath = "/70rjTrItEJCyr6u8zmAVQrdmcrP.jpg",
        artworkId = 1405L,
        title = "Dexter",
        releaseDateString = "2006-10-01",
        description = "Dexter Morgan, a forensics expert who leads a secret life as a killer of unconvicted criminals, is impressed by the work of a new serial killer.",
        voteAverage = 8.0f,
        voteCount = 206,
        duration = 53.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "dexter_S01E01.mkv",
            addedDateTime = 0L,
            path = "path/dexter_S01E01.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val fullDexter = FullArtwork.FullShow(
        artwork = dexterArtwork,
        seasons = listOf(dexterSeason1).toImmutableList(),
        episodes = listOf(dexterS1E1).toImmutableList(),
        genres = persistentListOf(
            Genre(id = 80, name = "Crime"),
            Genre(id = 18, name = "Drama"),
            Genre(id = 9648, name = "Mystery"),
        ).toImmutableList(),
    )

    val frierenArtwork = Artwork(
        id = 209867L,
        title = "Frieren: Beyond Journey's End",
        description = "After the party of heroes defeated the Demon King, they restored peace to the land and returned to lives of solitude. Generations pass, and the elven mage Frieren comes face to face with humanity's mortality. She takes on a new apprentice and promises to fulfill old friends' dying wishes. Can an elven mind make peace with the nature of life and death? Frieren embarks on her quest to find out.",
        imagePath = "/dqZENchTd7lp5zht7BdlqM7RBhD.jpg",
        bannerPath = "/rBOnrVlck7BIlGeWVlzYiZeg4l2.jpg",
        type = ContentType.SHOW,
        genreIds = persistentListOf(16, 10759, 18, 10765),
        logoPath = "/yQuc8JcBxRWXfRHrNUSM47gCXOo.png",
    )

    val frierenSeason1 = Season(
        id = 307972L,
        artworkId = 209867L,
        title = "Season 1",
        description = "",
        imagePath = "/yHsxHEugPPlOPqFZrPGvurltPjm.jpg",
        season = 1,
    )

    val frierenS1E1 = Episode(
        id = 3946240L,
        number = 1,
        season = 1,
        imagePath = "/7SfqQVmW125ugsktoRVTnRXpAkd.jpg",
        artworkId = 209867L,
        title = "The Journey's End",
        releaseDateString = "2023-09-29",
        description = "The world celebrates the Demon King's defeat at the hands of the Hero and his companions. Now that their great adventure is over, what will Frieren the mage do next?",
        voteAverage = 8.5f,
        voteCount = 61,
        duration = 26.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "frieren_S01E01.mkv",
            addedDateTime = 0L,
            path = "path/frieren_S01E01.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val fullFrieren = FullArtwork.FullShow(
        artwork = frierenArtwork,
        seasons = listOf(frierenSeason1).toImmutableList(),
        episodes = listOf(frierenS1E1).toImmutableList(),
        genres = persistentListOf(
            Genre(id = 16, name = "Animation"),
            Genre(id = 10759, name = "Action & Adventure"),
            Genre(id = 18, name = "Drama"),
            Genre(id = 10765, name = "Sci-Fi & Fantasy"),
        ).toImmutableList(),
    )

    val gossipGirlArtwork = Artwork(
        id = 1395L,
        title = "Gossip Girl",
        description = "An exclusive group of privileged teens from a posh prep school on Manhattan's Upper East Side whose lives revolve around the blog of the all-knowing albeit ultra-secretive Gossip Girl.",
        imagePath = "/ep03M6KKZGeljOizPEbt3Geja5n.jpg",
        bannerPath = "/5RWAjCYhu3D8Ai2QBYP7GjaxFb3.jpg",
        type = ContentType.SHOW,
        genreIds = persistentListOf(18),
        logoPath = "/28s1CA4zX9bgEiwftiZejlvXPE5.png",
    )

    val gossipGirlSeason1 = Season(
        id = 3558L,
        artworkId = 1395L,
        title = "Season 1",
        description = "The privileged prep school teens on Manhattan’s Upper East Side first learn that notorious party girl Serena Van Der Woodsen is back in town the way they learn all the important news in their lives–from the blog of the all-knowing albeit ultra-secretive Gossip Girl. Serena’s closest friend, Blair, is just as surprised as everyone else to find that Serena has suddenly ended her self-imposed exile to boarding school and returned to Manhattan. The tension between Blair and Serena isn’t lost on Gossip Girl, who is determined to uncover and fuel any and all scandals. Does it involve Serena’s younger brother Eric, Blair’s boyfriend Nate or Nate’s buddy Chuck?  Maybe it has something to do with Dan and his sister Jenny, whose middle-class background keeps them on the fringes of this exclusive clique who live for fashion, shopping and partying–along with gossip.",
        imagePath = "/twwO3sIsKWrykpFGVssn7RiOjyD.jpg",
        season = 1,
    )

    val gossipGirlS1E1 = Episode(
        id = 61963L,
        number = 1,
        season = 1,
        imagePath = "/rMbvEg7lZwaTT7VGKWMfuZ4E0mS.jpg",
        artworkId = 1395L,
        title = "Pilot",
        releaseDateString = "2007-09-19",
        description = "\"It girl\" Serena van der Woodsen has returned to Manhattan after a mysterious and self-imposed exile to boarding school. Serena's best friend, Blair Waldorf, has conflicted feelings about her friend's return since she has enjoyed being the Queen Bee during Serena's absence and might not be ready to relinquish her new position on the social ladder, not to mention the fact that she has always suspected there may be unspoken feelings between Serena and her longtime boyfriend, Nate.",
        voteAverage = 8.1f,
        voteCount = 26,
        duration = 43.minutes.inWholeMilliseconds,
        currentTime = 0L,
        status = Status.TO_WATCH,
        file = UserFile(
            name = "gossip_girl_S01E01.mkv",
            addedDateTime = 0L,
            path = "path/gossip_girl_S01E01.mkv",
            source = FileSource.LOCAL,
        ),
        isAvailable = true,
    )

    val fullGossipGirl = FullArtwork.FullShow(
        artwork = gossipGirlArtwork,
        seasons = listOf(gossipGirlSeason1).toImmutableList(),
        episodes = listOf(gossipGirlS1E1).toImmutableList(),
        genres = persistentListOf(
            Genre(id = 18, name = "Drama"),
        ).toImmutableList(),
    )

    val fullNarutoShippudenWithStatus = fullNarutoShippuden.copy(
        episodes = narutoEpisodesWithStatus.toImmutableList(),
    )

    val artworks = listOf(
        narutoShippudenArtwork,
        frierenArtwork,
        haikyuArtwork,
        dexterArtwork,
        gossipGirlArtwork,
    )

    val seasons = listOf(narutoShippudenSeason1, narutoShippudenSeason2, narutoShippudenSeason3, haikyuSeason1, dexterSeason1, frierenSeason1, gossipGirlSeason1)

    val episodes = listOf(narutoShippudenS1E1, narutoShippudenS1E2, narutoShippudenS1E3, narutoShippudenS1E4, narutoShippudenS1E5, narutoShippudenS2E33, narutoShippudenS2E34, narutoShippudenS2E35, narutoShippudenS3E54, narutoShippudenS3E55, narutoShippudenS3E56, haikyuS1E1, dexterS1E1, frierenS1E1, gossipGirlS1E1)

    val fullShows = listOf(
        fullNarutoShippuden,
        fullFrieren,
        fullHaikyu,
        fullDexter,
        fullGossipGirl,
    )

}
