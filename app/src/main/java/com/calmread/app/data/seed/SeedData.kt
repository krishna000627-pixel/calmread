package com.calmread.app.data.seed

import com.calmread.app.data.local.ArticleEntity
import com.calmread.app.data.local.FeedSourceEntity
import com.calmread.app.data.local.FolderEntity
import com.calmread.app.data.local.StoryClusterEntity

object Encoding {
    const val SEP = "\u001F"
    fun join(list: List<String>): String = list.joinToString(SEP)
    fun split(encoded: String): List<String> =
        if (encoded.isEmpty()) emptyList() else encoded.split(SEP)
}

object SeedData {
    private const val HOUR = 3_600_000L
    private const val DAY = 24 * HOUR
    private val now = System.currentTimeMillis()

    val folders = listOf(
        FolderEntity("world", "World", "🌍", 0xFF3E6B5EL),
        FolderEntity("tech", "Technology", "⌘", 0xFF3A5A78L),
        FolderEntity("science", "Science", "🔬", 0xFF6B5344L),
        FolderEntity("essays", "Long Reads", "✒️", 0xFF6D4C6BL)
    )

    val feeds = listOf(
        FeedSourceEntity("f_guardian", "The Morning Desk", "https://www.theguardian.com/world/rss", "world", "https://www.theguardian.com", now - 2 * HOUR, 0xFF2B4C6FL),
        FeedSourceEntity("f_wire", "Civic Wire", "https://feeds.bbci.co.uk/news/world/rss.xml", "world", "https://www.bbc.com/news", now - 3 * HOUR, 0xFF3E6B5EL),
        FeedSourceEntity("f_arstechnica", "Ars Technica", "https://feeds.arstechnica.com/arstechnica/index", "tech", "https://arstechnica.com", now - 1 * HOUR, 0xFF8A4B2AL),
        FeedSourceEntity("f_verge", "The Signal", "https://www.theverge.com/rss/index.xml", "tech", "https://www.theverge.com", now - 4 * HOUR, 0xFF3A5A78L),
        FeedSourceEntity("f_nature", "Quanta & Field", "https://www.quantamagazine.org/feed/", "science", "https://www.quantamagazine.org", now - 5 * HOUR, 0xFF6B5344L),
        FeedSourceEntity("f_aeon", "Quiet Essayist", "https://aeon.co/feed.rss", "essays", "https://aeon.co", now - 6 * HOUR, 0xFF6D4C6BL)
    )

    val clusters = listOf(
        StoryClusterEntity(
            id = "story_solid_state",
            title = "Solid-State Batteries Reach Grid Pilot Scale",
            summary = "Three independent reports track how next-generation solid electrolyte packs moved from lab benchmarks into municipal solar storage across Asia and Europe.",
            categoryTag = "Energy",
            folderId = "tech",
            accentHex = 0xFF3A5A78L,
            updatedAt = now - 2 * HOUR
        ),
        StoryClusterEntity(
            id = "story_ocean_cable",
            title = "Deep-Ocean Solar Mapping Expedition Reports First Finds",
            summary = "A multi-week oceanographic survey using autonomous gliders has mapped previously uncharted thermal vents and deep cold-water reefs.",
            categoryTag = "Climate",
            folderId = "science",
            accentHex = 0xFF6B5344L,
            updatedAt = now - 5 * HOUR
        ),
        StoryClusterEntity(
            id = "story_rail_corridor",
            title = "Night Trains Make a Quiet Return Across Intercity Corridors",
            summary = "Lower track access fees and redesigned sleeper cabins have pushed overnight rail ridership to a twenty-year high.",
            categoryTag = "Transit",
            folderId = "world",
            accentHex = 0xFF3E6B5EL,
            updatedAt = now - 9 * HOUR
        )
    )

    val articles = listOf(
        // Story 1: Solid-State Batteries (3 chronological articles)
        ArticleEntity(
            id = "a_ss_1",
            storyClusterId = "story_solid_state",
            feedId = "f_verge",
            sourceName = "The Signal",
            sourceAccentHex = 0xFF3A5A78L,
            title = "Consortium Unveils First 40 MWh Solid-State Storage Yard",
            titleHi = "कंसोर्टियम ने पहला 40 MWh सॉलिड-स्टेट स्टोरेज यार्ड लॉन्च किया",
            subtitle = "Engineers say ceramic separators eliminate thermal runaway concerns while trimming footprint by a third.",
            author = "Ananya Deshmukh",
            url = "https://example.com/solid-state-storage-yard",
            publishedAt = now - 2 * DAY,
            readingMinutes = 4,
            tagsJoined = Encoding.join(listOf("Energy", "Hardware")),
            folderId = "tech",
            quickTakeJoined = Encoding.join(
                listOf(
                    "First utility-scale 40 MWh solid-state site connects to a daytime solar feeder.",
                    "Ceramic separators remove flammable liquid electrolytes, lowering cooling costs.",
                    "Full commercial payback estimates still depend on two winters of cycling data."
                )
            ),
            paragraphsEncoded = Encoding.join(
                listOf(
                    "After nearly a decade of cautious laboratory promises, a regional energy consortium switched on its first forty-megawatt-hour solid-state storage yard outside Pune this morning. Unlike traditional lithium-ion containers that demand active liquid cooling, the new modules rely on dense ceramic separators that remain stable even at elevated ambient temperatures.",
                    "Project engineers emphasized that the breakthrough is less about headline energy density and more about land and safety margins. Municipal substations constrained by dense neighborhoods can now site backup storage a third smaller than conventional installations.",
                    "Independent analysts caution that upfront manufacturing costs remain roughly twenty-two percent higher than lithium iron phosphate packs. Still, utility planners note that eliminated fire-suppression infrastructure narrows the total lifecycle gap considerably."
                )
            ),
            translationsHiEncoded = Encoding.join(
                listOf(
                    "लगभग एक दशक के सतर्क प्रयोगशाला दावों के बाद, एक क्षेत्रीय ऊर्जा समूह ने आज सुबह पुणे के बाहर अपना पहला चालीस मेगावाट-घंटे का सॉलिड-स्टेट स्टोरेज यार्ड शुरू किया। पारंपरिक लिथियम-आयन कंटेनरों के विपरीत जिन्हें सक्रिय लिक्विड कूलिंग की आवश्यकता होती है, ये नए मॉड्यूल सघन सिरेमिक सेपरेटर पर निर्भर करते हैं जो अधिक तापमान में भी स्थिर रहते हैं।",
                    "परियोजना के इंजीनियरों ने ज़ोर देकर कहा कि यह सफलता केवल ऊर्जा घनत्व की नहीं, बल्कि जगह और सुरक्षा की भी है। घनी आबादी वाले इलाकों में स्थित नगर निगम सबस्टेशन अब पारंपरिक प्रणालियों की तुलना में एक-तिहाई छोटे स्थान पर बैकअप स्टोरेज लगा सकते हैं।",
                    "स्वतंत्र विश्लेषकों ने आगाह किया है कि शुरुआती निर्माण लागत अभी भी लिथियम आयरन फॉस्फेट पैक की तुलना में लगभग बाईस प्रतिशत अधिक है। फिर भी, योजनाकारों का मानना है कि अग्नि-शमन ढांचे की जरूरत कम होने से कुल जीवनचक्र लागत का अंतर काफी घट जाता है।"
                )
            ),
            coverPaletteHex = 0xFF2F4858L,
            isRead = false,
            isSaved = true,
            isOfflineReady = true
        ),
        ArticleEntity(
            id = "a_ss_2",
            storyClusterId = "story_solid_state",
            feedId = "f_arstechnica",
            sourceName = "Ars Technica",
            sourceAccentHex = 0xFF8A4B2AL,
            title = "How Dry-Pressing Ceramic Sheets Cut Scrap Rates in Half",
            titleHi = "ड्राई-प्रेसिंग सिरेमिक शीट ने उत्पादन बर्बादी को आधा कैसे किया",
            subtitle = "A quiet manufacturing change—not a new chemistry—unlocked reliable pilot volume.",
            author = "Marcus Lindholm",
            url = "https://example.com/dry-pressing-ceramic-sheets",
            publishedAt = now - 1 * DAY + 4 * HOUR,
            readingMinutes = 5,
            tagsJoined = Encoding.join(listOf("Manufacturing", "Energy")),
            folderId = "tech",
            quickTakeJoined = Encoding.join(
                listOf(
                    "Continuous roller kilns replaced slow batch ovens, cutting micro-cracks.",
                    "Factory scrap fell from 19% to under 9% across three consecutive pilot runs.",
                    "Open tooling specs allow smaller regional battery plants to adopt the line."
                )
            ),
            paragraphsEncoded = Encoding.join(
                listOf(
                    "Most public coverage of batteries focuses on exotic cathode recipes, yet factory managers insist the real bottleneck for solid-state cells has always been brittle ceramic dust. Microscopic fissures formed during solvent drying routinely ruined one in five sheets before assembly even began.",
                    "By switching to a solvent-free dry-pressing drum paired with gradual infrared annealing, the pilot line sliced scrap rates in half over ninety days. Energy consumption per finished cell also dropped by eighteen percent.",
                    "Suppliers say the quieter lesson applies across clean technology: incremental process discipline often beats headline lab breakthroughs when moving from prototype to infrastructure."
                )
            ),
            translationsHiEncoded = Encoding.join(
                listOf(
                    "बैटरी पर अधिकांश खबरें अनोखे कैथोड फ़ॉर्मूलों पर केंद्रित होती हैं, लेकिन फ़ैक्टरी प्रबंधकों का मानना है कि सॉलिड-स्टेट सेल की असली चुनौती हमेशा से नाज़ुक सिरेमिक परत रही है। सॉल्वेंट सूखने के दौरान बनने वाली सूक्ष्म दरारें असेंबली से पहले ही हर पांच में से एक शीट को खराब कर देती थीं।",
                    "सॉल्वेंट-रहित ड्राई-प्रेसिंग ड्रम और क्रमिक इन्फ्रारेड एनीलिंग अपनाकर, पायलट लाइन ने नब्बे दिनों में बर्बादी की दर आधी कर दी। प्रति सेल ऊर्जा खपत में भी अठारह प्रतिशत की कमी आई।",
                    "आपूर्तिकर्ताओं का कहना है कि यह शांत सबक पूरी क्लीन-टेक दुनिया पर लागू होता है: प्रोटोटाइप से बुनियादी ढांचे तक पहुंचने में प्रक्रिया का अनुशासन अक्सर बड़ी प्रयोगशाला घोषणाओं से ज़्यादा असरदार होता है।"
                )
            ),
            coverPaletteHex = 0xFF7B4B36L,
            isRead = false,
            isSaved = false,
            isOfflineReady = true
        ),
        ArticleEntity(
            id = "a_ss_3",
            storyClusterId = "story_solid_state",
            feedId = "f_guardian",
            sourceName = "The Morning Desk",
            sourceAccentHex = 0xFF2B4C6FL,
            title = "European Grid Operators Publish Shared Solid-State Safety Code",
            titleHi = "यूरोपीय ग्रिड ऑपरेटरों ने साझा सॉलिड-स्टेट सुरक्षा मानक जारी किए",
            subtitle = "Unified insurance and inspection rules clear the path for twelve urban microgrid tenders.",
            author = "Clara Novak",
            url = "https://example.com/eu-grid-safety-code",
            publishedAt = now - 2 * HOUR,
            readingMinutes = 3,
            tagsJoined = Encoding.join(listOf("Policy", "Energy")),
            folderId = "tech",
            quickTakeJoined = Encoding.join(
                listOf(
                    "Standardized testing replaces fragmented city-by-city fire permits.",
                    "Twelve municipal microgrid tenders now qualify for accelerated approval.",
                    "Insurers lowered baseline premiums for non-flammable stationary enclosures."
                )
            ),
            paragraphsEncoded = Encoding.join(
                listOf(
                    "Regulators from eleven grid districts jointly released the first unified safety code for stationary solid-state battery sites on Thursday. Until now, operators had to negotiate separate fire-marshal exceptions in nearly every municipality.",
                    "Under the updated framework, non-flammable solid enclosures placed beneath rail viaducts or hospital courtyards can follow a single inspection checklist. Insurers immediately welcomed the predictability, trimming baseline coverage estimates for pilot cities."
                )
            ),
            translationsHiEncoded = Encoding.join(
                listOf(
                    "ग्यारह ग्रिड ज़िलों के नियामकों ने गुरुवार को स्थिर सॉलिड-स्टेट बैटरी स्थलों के लिए पहला एकीकृत सुरक्षा मानक जारी किया। अब तक ऑपरेटरों को लगभग हर शहर में अलग-अलग अग्नि-सुरक्षा अनुमतियाँ लेनी पड़ती थीं।",
                    "नए ढांचे के तहत, रेलवे पुलों के नीचे या अस्पताल परिसरों में लगाए गए गैर-ज्वलनशील सॉलिड एनक्लोज़र एक ही जांच सूची का पालन कर सकेंगे। बीमा कंपनियों ने इस स्पष्टता का स्वागत करते हुए प्रीमियम अनुमानों में कमी की है।"
                )
            ),
            coverPaletteHex = 0xFF3E566BL,
            isRead = false,
            isSaved = false,
            isOfflineReady = true
        ),

        // Story 2: Deep Ocean Mapping (2 chronological articles)
        ArticleEntity(
            id = "a_oc_1",
            storyClusterId = "story_ocean_cable",
            feedId = "f_nature",
            sourceName = "Quanta & Field",
            sourceAccentHex = 0xFF6B5344L,
            title = "Silent Gliders Map Twelve Uncharted Vents in the Indian Ocean",
            titleHi = "साइलेंट ग्लाइडरों ने हिंद महासागर में बारह अज्ञात वेंट्स का नक्शा बनाया",
            subtitle = "Buoyancy-driven craft lingered quietly at 3,400 meters, capturing rare mineral plumes without disturbing life.",
            author = "Dr. Rohan Kulkarni",
            url = "https://example.com/indian-ocean-gliders",
            publishedAt = now - 1 * DAY - 3 * HOUR,
            readingMinutes = 6,
            tagsJoined = Encoding.join(listOf("Ocean", "Science")),
            folderId = "science",
            quickTakeJoined = Encoding.join(
                listOf(
                    "Zero-propeller gliders ran for six weeks on minimal battery reserves.",
                    "Twelve hydrothermal vents show unique mineral chemistry and translucent shrimp colonies.",
                    "Acoustic silence revealed whale migration corridors missed by diesel survey ships."
                )
            ),
            paragraphsEncoded = Encoding.join(
                listOf(
                    "Traditional research ships announce themselves miles before reaching a reef, scattering deep-water fish with engine rumble. This spring, a small team replaced propellers with six torpedo-shaped buoyancy gliders that simply sink, tilt, and rise through the abyss.",
                    "Across forty-two days along the Central Indian Ridge, the fleet charted twelve active hydrothermal vents absent from global bathymetry maps. High-resolution thermal traces revealed quiet chimneys nourishing translucent shrimp and pale tube worms in total darkness.",
                    "Because the gliders run almost silently, passive microphones mounted on their fins also captured faint low-frequency songs from blue whales passing miles above—opening a dual mission for conservation acoustics."
                )
            ),
            translationsHiEncoded = Encoding.join(
                listOf(
                    "पारंपरिक शोध जहाज चट्टान तक पहुंचने से मीलों पहले ही इंजन की गड़गड़ाहट से गहरे समुद्र की मछलियों को दूर भगा देते हैं। इस वसंत में, एक छोटी टीम ने प्रोपेलर की जगह छह शांत बायोएंसी ग्लाइडर भेजे जो धीरे-धीरे गहराई में उतरते और ऊपर उठते हैं।",
                    "सेंट्रल इंडियन रिज के किनारे बयालीस दिनों में, इस बेड़े ने बारह सक्रिय हाइड्रोथर्मल वेंट्स का पता लगाया जो विश्व मानचित्रों पर नहीं थे। थर्मल संकेतों से पूर्ण अंधकार में पनपने वाले पारदर्शी झींगों और दुर्लभ जीवों का पता चला।",
                    "ग्लाइडर लगभग पूर्णतः शांत चलने के कारण उनके फिन पर लगे माइक्रोफोन ने ऊपर से गुज़रती ब्लू व्हेल के धीमे गीत भी रिकॉर्ड किए, जिससे संरक्षण ध्वनिविज्ञान का एक नया अध्याय खुला है।"
                )
            ),
            coverPaletteHex = 0xFF4F4A3EL,
            isRead = false,
            isSaved = false,
            isOfflineReady = true
        ),
        ArticleEntity(
            id = "a_oc_2",
            storyClusterId = "story_ocean_cable",
            feedId = "f_wire",
            sourceName = "Civic Wire",
            sourceAccentHex = 0xFF3E6B5EL,
            title = "Marine Sanctuary Talks Expand After New Reef Survey Data",
            titleHi = "नए रीफ सर्वेक्षण के बाद समुद्री अभयारण्य पर चर्चा का विस्तार",
            subtitle = "Delegates cite the glider maps while debating shipping lane buffers and deep-seabed pauses.",
            author = "Nadia Okafor",
            url = "https://example.com/marine-sanctuary-talks",
            publishedAt = now - 5 * HOUR,
            readingMinutes = 4,
            tagsJoined = Encoding.join(listOf("Climate", "Policy")),
            folderId = "science",
            quickTakeJoined = Encoding.join(
                listOf(
                    "Open-access seabed maps strengthened calls for a temporary mining pause.",
                    "Fourteen coastal nations backed seasonal shipping corridor shifts.",
                    "Data will be archived in public academic repositories by autumn."
                )
            ),
            paragraphsEncoded = Encoding.join(
                listOf(
                    "Hours after the Central Indian Ridge survey released open-access bathymetry files, regional delegates proposed widening existing marine buffer zones by eighteen thousand square kilometers.",
                    "Scientists stressed that publishing the data openly keeps protection debates grounded in verifiable measurements rather than closed commercial assessments."
                )
            ),
            translationsHiEncoded = Encoding.join(
                listOf(
                    "सेंट्रल इंडियन रिज सर्वेक्षण द्वारा ओपन-एक्सेस मानचित्र जारी होने के कुछ ही घंटों बाद, क्षेत्रीय प्रतिनिधियों ने समुद्री सुरक्षा क्षेत्रों को अठारह हज़ार वर्ग किलोमीटर बढ़ाने का प्रस्ताव रखा।",
                    "वैज्ञानिकों ने ज़ोर दिया कि डेटा को सार्वजनिक करने से संरक्षण पर बहस बंद व्यावसायिक आकलनों के बजाय प्रमाणित माप पर आधारित रहती है।"
                )
            ),
            coverPaletteHex = 0xFF3B5A50L,
            isRead = false,
            isSaved = false,
            isOfflineReady = true
        ),

        // Story 3: Night Trains (2 chronological articles)
        ArticleEntity(
            id = "a_tr_1",
            storyClusterId = "story_rail_corridor",
            feedId = "f_guardian",
            sourceName = "The Morning Desk",
            sourceAccentHex = 0xFF2B4C6FL,
            title = "Why Sleepers Are Outselling Red-Eye Flights on Nine Routes",
            titleHi = "नौ मार्गों पर स्लीपर ट्रेनें देर रात की उड़ानों से ज़्यादा लोकप्रिय क्यों हो रही हैं",
            subtitle = "Private reading lamps, dependable quiet cars, and city-center arrivals win back tired travelers.",
            author = "Henrik Lind",
            url = "https://example.com/sleeper-trains-outsell-flights",
            publishedAt = now - 28 * HOUR,
            readingMinutes = 5,
            tagsJoined = Encoding.join(listOf("Transit", "Culture")),
            folderId = "world",
            quickTakeJoined = Encoding.join(
                listOf(
                    "Overnight ridership crossed 20-year highs across nine short-haul corridors.",
                    "Travelers cite zero airport security queues and real rest as decisive factors.",
                    "New solo capsule berths lifted off-peak weekday occupancy by 31%."
                )
            ),
            paragraphsEncoded = Encoding.join(
                listOf(
                    "For years, overnight rail was dismissed as charming nostalgia unfit for modern schedules. Yet booking ledgers across nine intercity corridors tell a calmer story: when travelers can board downtown at ten, read beneath a warm sconce, and step off rested at seven, the timetable sells itself.",
                    "Operators credit modest interior design tweaks rather than high-speed track billions. Sound-insulated doors, thick linen curtains, and a strict quiet-car policy turned solo berths into the fastest-selling tier on weekday business runs."
                )
            ),
            translationsHiEncoded = Encoding.join(
                listOf(
                    "वर्षों तक रात की रेल यात्रा को आधुनिक समय-सारिणी के लिए पुरानी याद भर मानकर खारिज किया गया। लेकिन नौ अंतर-शहरी मार्गों के बुकिंग आंकड़े एक शांत कहानी कहते हैं: जब यात्री रात दस बजे शहर के केंद्र से चढ़कर आराम से पढ़ें और सुबह सात बजे तरोताज़ा उतरें, तो ट्रेनें अपने आप भर जाती हैं।",
                    "संचालकों ने इसका श्रेय महंगी हाई-स्पीड पटरियों के बजाय समझदार डिज़ाइन को दिया है। ध्वनि-रोधी दरवाज़ों, मोटे लिनन पर्दों और शांत कोच नियम ने अकेले यात्रियों की सीटों को सबसे तेज़ी से बिकने वाली श्रेणी बना दिया है।"
                )
            ),
            coverPaletteHex = 0xFF3E6B5EL,
            isRead = false,
            isSaved = false,
            isOfflineReady = true
        ),
        ArticleEntity(
            id = "a_tr_2",
            storyClusterId = "story_rail_corridor",
            feedId = "f_wire",
            sourceName = "Civic Wire",
            sourceAccentHex = 0xFF3E6B5EL,
            title = "Night Rail Operators Cut Cross-Border Ticketing Friction",
            titleHi = "नाइट रेल ऑपरेटरों ने सीमा-पार टिकट बुकिंग की झंझट कम की",
            subtitle = "A shared booking ledger lets passengers combine two regional legs under one guaranteed transfer.",
            author = "Sofia Benitez",
            url = "https://example.com/night-rail-ticketing",
            publishedAt = now - 9 * HOUR,
            readingMinutes = 3,
            tagsJoined = Encoding.join(listOf("Transit", "World")),
            folderId = "world",
            quickTakeJoined = Encoding.join(
                listOf(
                    "Single-ticket guarantee now protects missed cross-border connections.",
                    "Real-time platform updates sync directly into mobile boarding passes.",
                    "Full rollout reaches 18 regional junctions before winter."
                )
            ),
            paragraphsEncoded = Encoding.join(
                listOf(
                    "A coalition of four national rail carriers agreed to honor unified through-ticketing for overnight services starting next month. Passengers whose sleeper arrives late will automatically receive a seat on the next connecting morning express at no extra charge.",
                    "Consumer advocates welcomed the change as the missing piece needed to make slow overland journeys feel as effortless as booking a single plane ticket."
                )
            ),
            translationsHiEncoded = Encoding.join(
                listOf(
                    "चार राष्ट्रीय रेल कंपनियों के गठबंधन ने अगले महीने से रात्रिकालीन सेवाओं के लिए एकीकृत टिकट प्रणाली पर सहमति जताई है। यदि कोई स्लीपर ट्रेन देर से पहुंचती है, तो यात्रियों को बिना अतिरिक्त शुल्क के अगली सुबह की कनेक्टिंग ट्रेन में सीट मिलेगी।",
                    "उपभोक्ता समूहों ने इस कदम को उस आखिरी कड़ी के रूप में सराहा है जो धीमी ज़मीनी यात्राओं को हवाई टिकट जितना आसान बनाती है।"
                )
            ),
            coverPaletteHex = 0xFF4C6B5EL,
            isRead = true,
            isSaved = false,
            isOfflineReady = true
        ),

        // Standalone long read essay (shows mixed Story Timelines + Single Articles cleanly!)
        ArticleEntity(
            id = "a_essay_1",
            storyClusterId = null,
            feedId = "f_aeon",
            sourceName = "Quiet Essayist",
            sourceAccentHex = 0xFF6D4C6BL,
            title = "In Praise of Reading Slowly in an Age of Infinite Scroll",
            titleHi = "अनंत स्क्रॉल के दौर में धीरे पढ़ने की कला",
            subtitle = "What happens to attention when we replace algorithmic feeds with finite editions and generous margins.",
            author = "Meera Krishnan",
            url = "https://example.com/reading-slowly",
            publishedAt = now - 3 * HOUR,
            readingMinutes = 7,
            tagsJoined = Encoding.join(listOf("Essays", "Design")),
            folderId = "essays",
            quickTakeJoined = Encoding.join(
                listOf(
                    "Finite reading lists give the mind a clear finish line and lower anxiety.",
                    "Generous line spacing and margins improve long-form comprehension noticeably.",
                    "Bilingual paragraph reading deepens memory by forcing gentle pauses."
                )
            ),
            paragraphsEncoded = Encoding.join(
                listOf(
                    "Every morning we hand our first clear hour to interfaces built to keep us scrolling rather than finishing. The endless river rewards novelty over comprehension and urgency over reflection—yet most of what truly shapes our judgment unfolds over days, not seconds.",
                    "A calm reader restores boundaries. When related reports are gathered into a single chronological thread, the mind stops chasing duplicate headlines and starts noticing sequence, cause, and proportion. Silence between lines of serif type becomes part of the meaning itself.",
                    "Reading across two languages sharpens that patience even further. Pausing to tap a single paragraph and compare an English sentence with its Hindi cadence turns passive skimming back into attentive craft."
                )
            ),
            translationsHiEncoded = Encoding.join(
                listOf(
                    "हर सुबह हम अपना पहला स्पष्ट घंटा ऐसे ऐप्स को सौंप देते हैं जो हमें पढ़कर खत्म करने के बजाय लगातार स्क्रॉल कराते रहने के लिए बने हैं। यह अंतहीन धारा समझ से ज़्यादा ताज़गी और चिंतन से ज़्यादा जल्दबाज़ी को पुरस्कृत करती है—जबकि हमारी समझ को असली आकार देने वाली बातें सेकंडों में नहीं, दिनों में सामने आती हैं।",
                    "एक शांत रीडर वे सीमाएं वापस लौटाता है। जब एक ही विषय की खबरें एक समयरेखा में सिमट जाती हैं, तो मन दोहराई गई सुर्खियों के पीछे भागना छोड़कर क्रम, कारण और संतुलन देखने लगता है। अक्षरों के बीच की ख़ाली जगह भी अर्थ का हिस्सा बन जाती है।",
                    "दो भाषाओं में साथ-साथ पढ़ना उस धैर्य को और निखारता है। किसी एक अनुच्छेद पर टैप कर अंग्रेज़ी वाक्य की हिंदी लय से तुलना करना, सरसरी नज़र को फिर से गहरी साधना में बदल देता है।"
                )
            ),
            coverPaletteHex = 0xFF6D4C6BL,
            isRead = false,
            isSaved = true,
            isOfflineReady = true
        ),

        ArticleEntity(
            id = "a_essay_2",
            storyClusterId = null,
            feedId = "f_aeon",
            sourceName = "Quiet Essayist",
            sourceAccentHex = 0xFF6D4C6BL,
            title = "Why Paper-Like E-Ink Screens Still Change How We Think",
            titleHi = "कागज़ जैसी ई-इंक स्क्रीन आज भी हमारे सोचने का ढंग क्यों बदलती है",
            subtitle = "Zero backlight glare, crisp monochrome contrast, and the quiet return of unhurried evening books.",
            author = "David Takahashi",
            url = "https://example.com/paper-like-eink",
            publishedAt = now - 16 * HOUR,
            readingMinutes = 5,
            tagsJoined = Encoding.join(listOf("Design", "Hardware")),
            folderId = "essays",
            quickTakeJoined = Encoding.join(
                listOf(
                    "Reflective displays reduce late-evening eye fatigue compared to backlit glass.",
                    "High-contrast monochrome typography strips away distracting accent noise.",
                    "Exporting web essays as clean EPUB files preserves long-term ownership."
                )
            ),
            paragraphsEncoded = Encoding.join(
                listOf(
                    "There is a curious physical relief in looking at letters that reflect room light rather than firing photons straight into your eyes. Monochrome contrast removes the subtle visual shouting of gradient banners and pulsing badges.",
                    "Even on a phone, switching a reader into a high-contrast E-Ink theme—pure paper white, deep ink black, crisp hairline dividers—borrows some of that discipline for a quiet ten-minute commute."
                )
            ),
            translationsHiEncoded = Encoding.join(
                listOf(
                    "उन अक्षरों को देखने में एक अनोखी मानसिक राहत है जो सीधे आंखों में रोशनी फेंकने के बजाय कमरे की रोशनी को परावर्तित करते हैं। मोनोक्रोम कंट्रास्ट रंग-बिरंगे बैनरों और चमकते बैज के शोर को पूरी तरह मिटा देता है।",
                    "एक सामान्य फ़ोन पर भी, रीडर को हाई-कंट्रास्ट ई-इंक थीम—शुद्ध कागज़ जैसा सफ़ेद, गहरी स्याही जैसा काला और साफ़ बारीक रेखाएं—में बदल देने से सफ़र के दस शांत मिनट भी किताब जैसे महसूस होने लगते हैं।"
                )
            ),
            coverPaletteHex = 0xFF424242L,
            isRead = false,
            isSaved = false,
            isOfflineReady = true
        )
    )
}
