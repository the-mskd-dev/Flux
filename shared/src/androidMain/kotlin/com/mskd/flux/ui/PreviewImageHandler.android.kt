package com.mskd.flux.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import com.mskd.flux.shared.R

private const val TMDB_IMAGE_BASE = "https://image.tmdb.org/t/p/"

private val previewDrawableMap: Map<String, Int> = mapOf(
    "/mDfJG3LC3Dqb67AZ52x3Z0jU0uB.jpg" to R.drawable.preview_movie_avengers_infinity_war_backdrop,
    "/iiFFPJduveJnb6D2TYKL4AFJIFn.png" to R.drawable.preview_movie_avengers_infinity_war_logo,
    "/7WsyChQLEftFiDOVTGkv3hFpyyt.jpg" to R.drawable.preview_movie_avengers_infinity_war_poster,
    "/xtdybjRRZ15mCrPOvEld305myys.jpg" to R.drawable.preview_movie_big_buck_bunny_backdrop,
    "/fHN6GnpWMjFfRFDahwTtG4XjL20.png" to R.drawable.preview_movie_big_buck_bunny_logo,
    "/i9jJzvoXET4D9pOkoEwncSdNNER.jpg" to R.drawable.preview_movie_big_buck_bunny_poster,
    "/subj7knTn4DeS6KS7qI66EQKe9i.jpg" to R.drawable.preview_movie_spider_man_brand_new_day_backdrop,
    "/dGMb0iSnNp7UMAHkKX63Kh6AJvy.png" to R.drawable.preview_movie_spider_man_brand_new_day_logo,
    "/bjiS5ipwxb9JFy3XRRN4OAilSeX.jpg" to R.drawable.preview_movie_spider_man_brand_new_day_poster,
    "/5vDuLrjJXFS9PTF7Q1xzobmYKR9.jpg" to R.drawable.preview_movie_star_wars_revenge_of_the_sith_backdrop,
    "/uqVHXsqPzsLyq1M4xfsglaZSN7l.png" to R.drawable.preview_movie_star_wars_revenge_of_the_sith_logo,
    "/xfSAoBEm9MNBjmlNcDYLvLSMlnq.jpg" to R.drawable.preview_movie_star_wars_revenge_of_the_sith_poster,
    "/mMtUybQ6hL24FXo0F3Z4j2KG7kZ.jpg" to R.drawable.preview_movie_your_name_backdrop,
    "/zKI7UKmsB5ywy6Rjs3wWvBfhafJ.png" to R.drawable.preview_movie_your_name_logo,
    "/vfJFJPepRKapMd5G2ro7klIRysq.jpg" to R.drawable.preview_movie_your_name_poster,
    "/mDLDvsx8PaZoEThkBdyaG1JxPdf.jpg" to R.drawable.preview_person_1,
    "/iYzEb3Aaz294F9QwXjqwNfXjLiG.jpg" to R.drawable.preview_person_103,
    "/cQJJ24S5gAIC21ewye4Zu1oJsIi.jpg" to R.drawable.preview_person_10850,
    "/3ekfkoj3YmRlCtez4OOZoVPiO7a.jpg" to R.drawable.preview_person_110927,
    "/jXNUz2higjqhQhf10TV9lMyJSce.jpg" to R.drawable.preview_person_1136406,
    "/qxdvBbkO8QBIdPETF8SJ87R5u4H.jpg" to R.drawable.preview_person_1161664,
    "/qke5rZusHsjSlvB0NKlJ5dQF5D.jpg" to R.drawable.preview_person_1210634,
    "/sFm8en1OZrdMYJ2w5bcHLMeaUSo.jpg" to R.drawable.preview_person_1212582,
    "/scGIyqmQC3A1mlWSYGd2STIqMLK.jpg" to R.drawable.preview_person_1216163,
    "/mjReG6rR7NPMEIWb1T4YWtV11ty.jpg" to R.drawable.preview_person_1245,
    "/7s1K2yQVF5iIWILaOfG7QrMZkXA.jpg" to R.drawable.preview_person_1245094,
    "/fHvIfE0Q7ab0DFlkNVFcXvTKX9y.jpg" to R.drawable.preview_person_1264228,
    "/fzjIkotjUHHs3wgftM9tqdsG8ph.jpg" to R.drawable.preview_person_1324666,
    "/3aGM6KpcCIEKOXP9510tzaKc8uw.jpg" to R.drawable.preview_person_1325230,
    "/udR4Cax2EecH3ZkATE4h6ejiGD9.jpg" to R.drawable.preview_person_1344919,
    "/cPydoy2sSqFDsbXeBPmzQGPmq0R.jpg" to R.drawable.preview_person_1369100,
    "/qqDsryavx9rwSMhDAxW6OC7oNQg.jpg" to R.drawable.preview_person_1373737,
    "/texxoBV4naFHyuSii6jyxlfuEvK.jpg" to R.drawable.preview_person_1425616,
    "/j6Euv6cfgGxQhA7kf9MSenfB8Vl.jpg" to R.drawable.preview_person_1580160,
    "/6tM8GU7QvrdUCvR4kxqVUZivtvO.jpg" to R.drawable.preview_person_1588597,
    "/k7rP0YqnZfOy2UUDHfAsretHBnk.jpg" to R.drawable.preview_person_1590797,
    "/cjqzZKv7iCDk2o5Wp2TlhxuQi52.jpg" to R.drawable.preview_person_164380,
    "/53YhaL4xw4Sb1ssoHkeSSBaO29c.jpg" to R.drawable.preview_person_1649152,
    "/nuDFEGyuL4b1u5JUNee7WmJfgp3.jpg" to R.drawable.preview_person_1668610,
    "/3bOGNsHlrswhyW79uvIHH1V43JI.jpg" to R.drawable.preview_person_16828,
    "/7QpneI3HoZCCDVPyWx3p3t7yeo7.jpg" to R.drawable.preview_person_16851,
    "/hqEgJYEUvZvL9ytmmiYBbbt63qd.jpg" to R.drawable.preview_person_17244,
    "/56LwfMaMge2LmWYI46O6R2Wm0YX.jpg" to R.drawable.preview_person_1736,
    "/umhTmcVF26qZKEpSfG1ZNpcbs9D.jpg" to R.drawable.preview_person_1896,
    "/aSH27tGD4PJoCO54RQnARSSSIQy.jpg" to R.drawable.preview_person_19498,
    "/hBJx5tpLA2vkXqfkPZosGjW4e8C.jpg" to R.drawable.preview_person_1972402,
    "/8Wc0qiU443QreZYAJmBwzMwW8uQ.jpg" to R.drawable.preview_person_19801,
    "/bEA15zMnkcXlRroYjKrFUWiiK7y.jpg" to R.drawable.preview_person_2028037,
    "/sI2M7uu76HUkJk562siAK8vt50.jpg" to R.drawable.preview_person_21662,
    "/eol7Ul4buAam9SmJDuFIWln0Cd3.jpg" to R.drawable.preview_person_219659,
    "/qdfRtvPCj51C9Uy5VEgjgj69JyV.jpg" to R.drawable.preview_person_2231,
    "/8ZJIiwIVF2zDyyFr7oXewj0eEuu.jpg" to R.drawable.preview_person_224413,
    "/ut7ewXjdgUmgkhJ1EtbOo9tbc7s.jpg" to R.drawable.preview_person_225730,
    "/o0XZFXc50z28ICUpvfZ1QcTL2Yt.jpg" to R.drawable.preview_person_2279389,
    "/w1E8n9gl2HcZEhfBOXdVzMvIlzg.jpg" to R.drawable.preview_person_22821,
    "/vIhxKBwqV19CwHdPuycmkchYOba.jpg" to R.drawable.preview_person_25879,
    "/cqEAblt0KJRIGyMXhj5OM5WJ9SN.jpg" to R.drawable.preview_person_27762,
    "/q2UDxfwWnmXTB7khOUF3J9puBVP.jpg" to R.drawable.preview_person_3061,
    "/5qHNjhtjMD4YWH3UP0rm4tKwxCL.jpg" to R.drawable.preview_person_3223,
    "/dD04JlfW5N8bVrx7Cawn4A6g1xp.jpg" to R.drawable.preview_person_33181,
    "/69D3JqJslcqJ1lqwcet2zGRAr7n.jpg" to R.drawable.preview_person_33286,
    "/cc5gOrkI2vO1sAWynTjCJ1S9qIn.jpg" to R.drawable.preview_person_505710,
    "/edPU5HxncLWa1YkgRPNkSd68ONG.jpg" to R.drawable.preview_person_524,
    "/7VLHqXS3Vg67rFWN5NThFYvlaau.jpg" to R.drawable.preview_person_53820,
    "/sQeNgRFfCjt3EHMuaJBm8jRCLgw.jpg" to R.drawable.preview_person_53828,
    "/8J6YWr75agcmLGBJtvC4EgGHS5M.jpg" to R.drawable.preview_person_53924,
    "/n0hKZHujbdzjkti2y4s7w48boTB.jpg" to R.drawable.preview_person_56457,
    "/ewtzT2ZMIX2DNyGUUkHLn36fjgF.jpg" to R.drawable.preview_person_57027,
    "/oWQG50XE8uTYYskUOs5LLj4dMZS.jpg" to R.drawable.preview_person_59175,
    "/c876ZM5ObwYgXksrRWNNrL9KeZg.jpg" to R.drawable.preview_person_6,
    "/yWZILsr2mBQBCG1LOcCYYshIbts.jpg" to R.drawable.preview_person_60899,
    "/toJbvangSsh9MQHFU9MxQi3S6h6.jpg" to R.drawable.preview_person_6365,
    "/wz3MRiMmoz6b5X3oSzMRC9nLxY1.jpg" to R.drawable.preview_person_71580,
    "/piQGdoIQOF3C1EI5cbYZLAW1gfj.jpg" to R.drawable.preview_person_74568,
    "/mb2JbT8s6LIgaxj6QTph0NW1pmI.jpg" to R.drawable.preview_person_7908,
    "/jnW2Gn2NlR2uwOCeyOuzypnTmkH.jpg" to R.drawable.preview_person_81244,
    "/zNjrblq3xS1idpCsmSl5P5eTon7.jpg" to R.drawable.preview_person_82055,
    "/szqqQ8T0gzuSxjU2rnWcthsaSJT.jpg" to R.drawable.preview_person_82056,
    "/evB6vKUbm0CKgBcgikPeFXdwd29.jpg" to R.drawable.preview_person_82057,
    "/6P8sa2eR2wpNkA1n1NVHREaeXPV.jpg" to R.drawable.preview_person_85825,
    "/bU2vogWmnTWiQEwUADWlnBqAPhJ.jpg" to R.drawable.preview_person_89832,
    "/3BpYtYRiLAmTNbCm2LXlXnkMRit.jpg" to R.drawable.preview_person_89968,
    "/a5Mkd66GV1l3c9bZZtnvjUf33T2.jpg" to R.drawable.preview_person_936275,
    "/mSTqMg8fls9pJO3Qwe47nawJ4vX.jpg" to R.drawable.preview_person_9714,
    "/gEjEDNGt3CHsyzFQdNqewZVbh0.jpg" to R.drawable.preview_person_9720,
    "/nS5ZSmrX92lu1GYAlXZye1mkDfd.jpg" to R.drawable.preview_show_dexter_backdrop,
    "/rwjo9lVSmBJkZtHgyNfsYMHYBL4.png" to R.drawable.preview_show_dexter_logo,
    "/i8ORB1biusVy703lGxUi5Rle6zA.jpg" to R.drawable.preview_show_dexter_poster,
    "/70rjTrItEJCyr6u8zmAVQrdmcrP.jpg" to R.drawable.preview_show_dexter_s1_e1_still,
    "/rmhoMEHK3ZP2EAXX2VpxuKpW3Bf.jpg" to R.drawable.preview_show_dexter_s1_poster,
    "/rBOnrVlck7BIlGeWVlzYiZeg4l2.jpg" to R.drawable.preview_show_frieren_backdrop,
    "/yQuc8JcBxRWXfRHrNUSM47gCXOo.png" to R.drawable.preview_show_frieren_logo,
    "/dqZENchTd7lp5zht7BdlqM7RBhD.jpg" to R.drawable.preview_show_frieren_poster,
    "/7SfqQVmW125ugsktoRVTnRXpAkd.jpg" to R.drawable.preview_show_frieren_s1_e1_still,
    "/yHsxHEugPPlOPqFZrPGvurltPjm.jpg" to R.drawable.preview_show_frieren_s1_poster,
    "/5RWAjCYhu3D8Ai2QBYP7GjaxFb3.jpg" to R.drawable.preview_show_gossip_girl_backdrop,
    "/28s1CA4zX9bgEiwftiZejlvXPE5.png" to R.drawable.preview_show_gossip_girl_logo,
    "/ep03M6KKZGeljOizPEbt3Geja5n.jpg" to R.drawable.preview_show_gossip_girl_poster,
    "/rMbvEg7lZwaTT7VGKWMfuZ4E0mS.jpg" to R.drawable.preview_show_gossip_girl_s1_e1_still,
    "/twwO3sIsKWrykpFGVssn7RiOjyD.jpg" to R.drawable.preview_show_gossip_girl_s1_poster,
    "/zr1MDQCPVB5uJEHxiO6Tukn4OjH.jpg" to R.drawable.preview_show_haikyu_backdrop,
    "/p5FxSYg0sOqnOQqfT8LLFxDyfI6.png" to R.drawable.preview_show_haikyu_logo,
    "/8WEr48swcqe89Zsy5sdrGCASlIg.jpg" to R.drawable.preview_show_haikyu_poster,
    "/uXQBduC3R6xRrmJY0QpR7UqHqtQ.jpg" to R.drawable.preview_show_haikyu_s1_e1_still,
    "/1Rfa9o5H6ZlXzbDVNlw4jULdXpi.jpg" to R.drawable.preview_show_haikyu_s1_poster,
    "/z0YhJvomqedHF85bplUJEotkN5l.jpg" to R.drawable.preview_show_naruto_shippuden_backdrop,
    "/qopvxH4C4YIoeJWss0EVLv13rgW.png" to R.drawable.preview_show_naruto_shippuden_logo,
    "/kV27j3Nz4d5z8u6mN3EJw9RiLg2.jpg" to R.drawable.preview_show_naruto_shippuden_poster,
    "/lFg0YnHI7sJkPSv38a8ctE96sqr.jpg" to R.drawable.preview_show_naruto_shippuden_s1_e1_still,
    "/A9cFPkHjWoipVwyvk1W8Oj601n0.jpg" to R.drawable.preview_show_naruto_shippuden_s1_e2_still,
    "/3ZhyOj5btCsLximupjKCBvNgNnd.jpg" to R.drawable.preview_show_naruto_shippuden_s1_e3_still,
    "/qiYNA4LdqhBZbM0kBqBv5MASvVs.jpg" to R.drawable.preview_show_naruto_shippuden_s1_e4_still,
    "/vxaK3b4JLtz44ApG7xp7xrCtdoS.jpg" to R.drawable.preview_show_naruto_shippuden_s1_e5_still,
    "/cZVmDRYOPjGRpcmXBwH7RULiS4v.jpg" to R.drawable.preview_show_naruto_shippuden_s1_poster,
    "/pfno022tcGELshUKfakUYfpUXHj.jpg" to R.drawable.preview_show_naruto_shippuden_s2_e34_still,
    "/97O9irZPuV08ZLPQIPea434UG6R.jpg" to R.drawable.preview_show_naruto_shippuden_s2_e35_still,
    "/tq4UidtV47OkUbx8fIxMFlK3dAA.jpg" to R.drawable.preview_show_naruto_shippuden_s2_poster,
    "/idGgNw7PluhW3ZVwAYTBNwAoNrv.jpg" to R.drawable.preview_show_naruto_shippuden_s3_e54_still,
    "/ggFFr4J0BqbFC4gAJFYQdFul7P3.jpg" to R.drawable.preview_show_naruto_shippuden_s3_e55_still,
    "/1vX2ZCv9aENT1HCOeBR4QTBLyOp.jpg" to R.drawable.preview_show_naruto_shippuden_s3_e56_still,
    "/nRk4DOpHKEoyhpGKw8GjYNIt56m.jpg" to R.drawable.preview_show_naruto_shippuden_s3_poster,
    "path/big_buck_bunny.mkv" to R.drawable.preview_movie_big_buck_bunny_backdrop,
    "path/spider_man_brand_new_day.mkv" to R.drawable.preview_movie_spider_man_brand_new_day_backdrop,
    "path/your_name.mkv" to R.drawable.preview_movie_your_name_backdrop,
    "path/avengers_infinity_war.mkv" to R.drawable.preview_movie_avengers_infinity_war_backdrop,
    "path/star_wars_revenge_of_the_sith.mkv" to R.drawable.preview_movie_star_wars_revenge_of_the_sith_backdrop,
    "path/naruto_shippuden_S01E01.mkv" to R.drawable.preview_show_naruto_shippuden_s1_e1_still,
    "path/naruto_shippuden_S01E02.mkv" to R.drawable.preview_show_naruto_shippuden_s1_e2_still,
    "path/naruto_shippuden_S01E03.mkv" to R.drawable.preview_show_naruto_shippuden_s1_e3_still,
    "path/naruto_shippuden_S01E04.mkv" to R.drawable.preview_show_naruto_shippuden_s1_e4_still,
    "path/naruto_shippuden_S01E05.mkv" to R.drawable.preview_show_naruto_shippuden_s1_e5_still,
    "path/haikyu_S01E01.mkv" to R.drawable.preview_show_haikyu_s1_e1_still,
    "path/dexter_S01E01.mkv" to R.drawable.preview_show_dexter_s1_e1_still,
    "path/frieren_S01E01.mkv" to R.drawable.preview_show_frieren_s1_e1_still,
    "path/gossip_girl_S01E01.mkv" to R.drawable.preview_show_gossip_girl_s1_e1_still,
)

private fun normalizePreviewKey(data: Any?): String? {
    val raw = data as? String ?: return null
    val baseIdx = raw.lastIndexOf(TMDB_IMAGE_BASE)
    if (baseIdx < 0) return raw
    val afterBase = raw.substring(baseIdx + TMDB_IMAGE_BASE.length)
    val slashIndex = afterBase.indexOf('/')
    return if (slashIndex >= 0) afterBase.substring(slashIndex) else raw
}

@OptIn(ExperimentalCoilApi::class)
@Composable
actual fun rememberPreviewImageHandler(): AsyncImagePreviewHandler {
    val context = LocalContext.current
    return remember(context) {
        AsyncImagePreviewHandler { request ->
            val key = normalizePreviewKey(request.data)
            val resId = key?.let { previewDrawableMap[it] }
            val drawable = resId?.let { ContextCompat.getDrawable(context, it) }
            drawable?.asImage() ?: ColorImage(Color.DarkGray.toArgb())
        }
    }
}
