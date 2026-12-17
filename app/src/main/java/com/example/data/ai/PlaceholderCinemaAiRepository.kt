package com.example.data.ai

import com.example.data.local.CharacterProfileEntity
import com.example.data.local.FilmProjectEntity
import com.example.data.local.ScriptSceneEntity
import com.example.data.local.StoryboardShotEntity
import com.example.data.local.WorldEnvironmentEntity
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * Offline local preview implementation that generates structured, clearly labeled
 * sample production bibles tailored to the user's seed prompt and selected genre
 * without making any network calls or embedding API keys.
 */
class PlaceholderCinemaAiRepository : CinemaAiRepository {

    override val isPlaceholderMode: Boolean = true

    override suspend fun synthesizeProductionBible(
        prompt: String,
        genre: String,
        aspectRatio: String,
        onStageProgress: (String) -> Unit
    ): GeneratedProductionDraft {
        val cleanPrompt = prompt.trim()
        val shortSeed = cleanPrompt.take(52).let {
            if (cleanPrompt.length > 52) "$it…" else it
        }
        val keywords = extractKeywords(cleanPrompt)
        val primaryMotif = keywords.getOrElse(0) { shortSeed.take(18).trim() }
        val secondaryMotif = keywords.getOrElse(1) { primaryMotif }
        val titleHook = buildTitleHook(keywords, shortSeed)
        val variantSeed = abs(cleanPrompt.hashCode())

        onStageProgress("تحليل البذرة القصصية وصياغة الرؤية الإخراجية…")
        delay(220)

        onStageProgress("بناء ملفات الشخصيات والعوالم البصرية…")
        delay(220)

        onStageProgress("كتابة مشاهد السيناريو وقائمة اللقطات…")
        delay(220)

        val blueprint = selectGenreBlueprint(genre, variantSeed)
        val framingNote = when (aspectRatio) {
            "9:16" -> "تكوين عمودي يبرز الشموخ المعماري وقرب الوجوه"
            "16:9" -> "تكوين متوازن عريض يجمع الشخصية بمحيطها الدرامي"
            else -> "تكوين سينمائي عريض (Scope) يعتمد على التناظر والفضاء السلبي"
        }

        val project = FilmProjectEntity(
            title = "${blueprint.titlePrefix}: $titleHook [معاينة محلية]",
            originalPrompt = cleanPrompt,
            genre = genre,
            aspectRatio = aspectRatio,
            logline = "[معاينة محلية] في عالم يهيمن عليه هاجس «$primaryMotif»، يجد ${blueprint.hero.name} نفسه أمام لغز يرتبط بـ«$secondaryMotif»، في رحلة تقلب موازين حياته انطلاقاً من فكرة: $shortSeed.",
            synopsis = "[مسودة إنتاج محلية — تم صياغتها دون اتصال بالشبكة]\n\n" +
                "تنطلق الأحداث من النواة التي طرحتها: «$cleanPrompt».\n\n" +
                "• الفصل الأول (الشرارة): لحظة سكون مشحونة داخل ${blueprint.primaryEnv.name} تكشف عن أثر غير مألوف لـ«$primaryMotif»، فيقرر ${blueprint.hero.name} تتبع الخيط رغم تحذيرات ${blueprint.ally.name}.\n" +
                "• الفصل الثاني (التصعيد): تتقاطع المسارات عند ${blueprint.secondaryEnv.name} حين يكشف ${blueprint.antagonist.name} عن خطته للسيطرة على سر «$secondaryMotif»، ما يضع التحالف الهش أمام اختبار الثقة.\n" +
                "• الفصل الثالث (الذروة والتحول): مواجهة بصرية حاسمة تنتهي باختيار مصيري يعيد رسم ملامح العالم ويمنح الحكاية صداها الإنساني.",
            visualDirection = "نسبة العرض $aspectRatio مع $framingNote، واستخدام ${blueprint.lensNote} لفصل الشخصيات عن الخلفية ومنح كل إطار هوية بصرية متماسكة.",
            colorPaletteSummary = blueprint.palette,
            musicDirection = blueprint.musicStyle,
            soundDesignNotes = blueprint.soundNotes.replace("{motif}", primaryMotif),
            isSamplePreview = true
        )

        val characters = listOf(
            CharacterProfileEntity(
                projectId = 0,
                name = blueprint.hero.name,
                role = blueprint.hero.role,
                archetype = blueprint.hero.archetype,
                appearance = blueprint.hero.appearance,
                motivation = "كشف الحقيقة الكامنة خلف «$primaryMotif» وإتمام ما بدأت به فكرة «$shortSeed» قبل فوات الأوان.",
                wardrobeAndProps = blueprint.hero.wardrobe,
                imagePrompt = "Cinematic character portrait, ${blueprint.hero.promptCue}, ${blueprint.styleEnglish} aesthetic, subtle warm golden rim lighting, 85mm lens, shallow depth of field, film grain"
            ),
            CharacterProfileEntity(
                projectId = 0,
                name = blueprint.ally.name,
                role = blueprint.ally.role,
                archetype = blueprint.ally.archetype,
                appearance = blueprint.ally.appearance,
                motivation = "حماية التوازن الهش المحيط بـ«$secondaryMotif» ومنع تكرار خطأ قديم يدفع الجميع ثمنه.",
                wardrobeAndProps = blueprint.ally.wardrobe,
                imagePrompt = "Cinematic character portrait, ${blueprint.ally.promptCue}, ${blueprint.styleEnglish} lighting, refined dark wardrobe with muted metallic accents, 50mm lens, ultra detailed"
            ),
            CharacterProfileEntity(
                projectId = 0,
                name = blueprint.antagonist.name,
                role = blueprint.antagonist.role,
                archetype = blueprint.antagonist.archetype,
                appearance = blueprint.antagonist.appearance,
                motivation = "إحكام السيطرة على «$primaryMotif» وفرض نظام صارم يُخفي آثار «$secondaryMotif» إلى الأبد.",
                wardrobeAndProps = blueprint.antagonist.wardrobe,
                imagePrompt = "Cinematic antagonist portrait emerging from deep shadow, ${blueprint.antagonist.promptCue}, golden slit light across eyes, ${blueprint.styleEnglish} film still"
            )
        )

        val environments = listOf(
            WorldEnvironmentEntity(
                projectId = 0,
                name = blueprint.primaryEnv.name,
                eraAndWeather = blueprint.primaryEnv.weather,
                lightingMood = blueprint.primaryEnv.lighting,
                architecturalDetails = "${blueprint.primaryEnv.details} تظهر في الأرجاء دلائل خفية ترتبط بـ«$primaryMotif».",
                imagePrompt = "Wide cinematic concept art, ${blueprint.primaryEnv.promptCue}, volumetric light beams, ${blueprint.styleEnglish} atmosphere, aspect ratio $aspectRatio"
            ),
            WorldEnvironmentEntity(
                projectId = 0,
                name = blueprint.secondaryEnv.name,
                eraAndWeather = blueprint.secondaryEnv.weather,
                lightingMood = blueprint.secondaryEnv.lighting,
                architecturalDetails = "${blueprint.secondaryEnv.details} تشكّل هذه المساحة خلفية الصدام حول «$secondaryMotif».",
                imagePrompt = "Atmospheric environment concept art, ${blueprint.secondaryEnv.promptCue}, dramatic contrast lighting, ${blueprint.styleEnglish} cinema style, aspect ratio $aspectRatio"
            )
        )

        val heroFirst = blueprint.hero.name.substringBefore(" ")
        val allyFirst = blueprint.ally.name.substringBefore(" ")
        val antagonistFirst = blueprint.antagonist.name.substringBefore(" ")

        val scenes = listOf(
            ScriptSceneEntity(
                projectId = 0,
                sceneNumber = 1,
                heading = "داخلي / ${blueprint.primaryEnv.name} — ليل",
                actionDescription = "تنزلق الكاميرا ببطء لتكشف $heroFirst واقفاً وسط ${blueprint.primaryEnv.name}. يلتقط تفصيلاً يرتبط بـ«$primaryMotif» بينما يتردد صدى خطوات حذرة من الممر البعيد، في تجسيد مباشر لفكرة: $cleanPrompt.",
                dialogueBlock = "$heroFirst (بهمس متوتر):\nكل أثر عن $primaryMotif كان أمام أعيننا… لكن أحداً لم يجرؤ على الاقتراب.\n\n$allyFirst (من الظل):\nالاقتراب سهل يا $heroFirst، الأصعب هو ما سيتغيّر فينا لحظة نعرف الحقيقة.",
                lightingAndAudioCue = blueprint.scene1Cue
            ),
            ScriptSceneEntity(
                projectId = 0,
                sceneNumber = 2,
                heading = "خارجي / ${blueprint.secondaryEnv.name} — فجر",
                actionDescription = "يتقدم $antagonistFirst بخطوات محسوبة نحو منتصف ${blueprint.secondaryEnv.name}. تتباين الإضاءة خلفه وهو ينظر إلى $heroFirst و$allyFirst بينما يخيم ثقل سر «$secondaryMotif» على المكان.",
                dialogueBlock = "$antagonistFirst (بنبرة باردة):\nالعالم ينجو بالنسيان… وأنت تصرّ على إيقاظ ما دُفن حول $secondaryMotif.\n\n$heroFirst (بحزم):\nالنسيان لا يحمي أحداً، بل يؤجّل الانهيار فقط.",
                lightingAndAudioCue = blueprint.scene2Cue
            ),
            ScriptSceneEntity(
                projectId = 0,
                sceneNumber = 3,
                heading = "داخلي / ${blueprint.climaxLocation} — لحظة التحول",
                actionDescription = "تقترب العدسة من ملامح $heroFirst وهو يحسم قراره الأخير أمام رمز «$primaryMotif». ينساب ضوء دافئ متصاعد يغمر الإطار تدريجياً ويبدّل سكون الظلام إلى مشهد مفتوح على بداية جديدة.",
                dialogueBlock = "$allyFirst (صوت خارج الإطار):\nمهما كانت الكلفة… الآن تبدأ الحكاية الحقيقية.",
                lightingAndAudioCue = blueprint.scene3Cue
            )
        )

        val shots = listOf(
            StoryboardShotEntity(
                projectId = 0,
                shotNumber = "SH-01",
                sceneRef = "مشهد 1",
                framingAndLens = "لقطة تأسيسية واسعة • 24mm",
                cameraMovement = "هبوط علوي بطيء (Crane Down)",
                visualAction = "كشف ${blueprint.primaryEnv.name} بالكامل مع خيط ضوء يسقط على $heroFirst في مركز الإطار.",
                audioSfx = blueprint.shot1Sfx,
                durationSeconds = 7,
                imagePrompt = "Extreme wide establishing shot, lone figure inside ${blueprint.primaryEnv.promptCue}, single dramatic beam of light, $aspectRatio cinema still"
            ),
            StoryboardShotEntity(
                projectId = 0,
                shotNumber = "SH-02",
                sceneRef = "مشهد 1",
                framingAndLens = "لقطة قريبة جداً (ECU) • 85mm",
                cameraMovement = "ثابتة بعمق ميدان ضحل",
                visualAction = "تركيز دقيق على يدي $heroFirst وهو يتفحّص الدليل المرتبط بـ«$primaryMotif» وسط ذرات غبار مضيئة.",
                audioSfx = "تفاصيل لمس مكبّرة + نبض قلب بطيء",
                durationSeconds = 4,
                imagePrompt = "Extreme close up of hands inspecting mysterious artifact in floating dust motes and warm amber light, 85mm lens, shallow depth of field"
            ),
            StoryboardShotEntity(
                projectId = 0,
                shotNumber = "SH-03",
                sceneRef = "مشهد 2",
                framingAndLens = "لقطة متوسطة منخفضة • 35mm",
                cameraMovement = "انزلاق جانبي (Dolly Track)",
                visualAction = "ظهور $allyFirst و$heroFirst عند ${blueprint.secondaryEnv.name} في مواجهة ظل $antagonistFirst.",
                audioSfx = blueprint.shot3Sfx,
                durationSeconds = 6,
                imagePrompt = "Medium low-angle cinematic shot at ${blueprint.secondaryEnv.promptCue}, tense standoff silhouettes, ${blueprint.styleEnglish}"
            ),
            StoryboardShotEntity(
                projectId = 0,
                shotNumber = "SH-04",
                sceneRef = "مشهد 2",
                framingAndLens = "لقطة فوق الكتف (OTS) • 50mm",
                cameraMovement = "حركة يدوية طفيفة (Handheld)",
                visualAction = "حوار المواجهة مع انتقال التركيز (Rack Focus) من نظرة $antagonistFirst إلى قبضة $heroFirst.",
                audioSfx = "تصاعد وتريات متوتر وتلاشٍ تدريجي للخلفية",
                durationSeconds = 5,
                imagePrompt = "Over-the-shoulder cinematic shot, dramatic confrontation, rack focus, golden rim light, ${blueprint.styleEnglish}"
            ),
            StoryboardShotEntity(
                projectId = 0,
                shotNumber = "SH-05",
                sceneRef = "مشهد 3",
                framingAndLens = "لقطة ختامية صاعدة • 40mm Anamorphic",
                cameraMovement = "تراجع للخلف مع صعود (Pull Back & Tilt Up)",
                visualAction = "غمر الإطار بضوء دافئ يكشف أثر قرار $heroFirst داخل ${blueprint.climaxLocation}.",
                audioSfx = "صمت مفاجئ لثانية واحدة ثم ذروة موسيقية مهيبة",
                durationSeconds = 8,
                imagePrompt = "Climactic anamorphic shot, warm golden light flooding dark dramatic chamber, epic ${blueprint.styleEnglish} finale, $aspectRatio"
            )
        )

        return GeneratedProductionDraft(
            project = project,
            characters = characters,
            environments = environments,
            scenes = scenes,
            shots = shots
        )
    }

    override suspend fun expandScene(
        scene: ScriptSceneEntity,
        projectTitle: String,
        directorInstruction: String
    ): ScriptSceneEntity {
        delay(220)
        val instruction = directorInstruction.trim()
        val lower = instruction.lowercase()

        val (actionAdd, dialogueAdd, cueAdd) = when {
            lower.containsAny("توتر", "خوف", "رعب", "خطر", "صراع", "مواجه") -> Triple(
                "تضيق زاوية العدسة تدريجياً؛ تتسارع أنفاس الحاضرين بينما تتقطع الظلال على الجدران مع تصاعد الإحساس بالخطر الوشيك.",
                "صوت مبحوح:\nلا تلتفت الآن… نحن لسنا وحدنا في هذا المكان.",
                " + دقات إيقاع منخفضة متسارعة وتعتيم جزئي للحواف."
            )
            lower.containsAny("حوار", "كلام", "جدال", "اعتراف", "سر") -> Triple(
                "تثبت الكاميرا في لقطة متوسطة تسمح للصمت بين الجمل بحمل الثقل الدرامي الكامل قبل تبادل النظرات.",
                "المتحدث الأول:\nأخفيتُ عنك ذلك لأنني ظننته سيحميك.\n\nالمتحدث الثاني (بهدوء جارح):\nالصمت لم يحمِ سوى خوفك.",
                " + خفض الموسيقى الخلفية لإبراز نبرة الصوت والأنفاس."
            )
            lower.containsAny("حركة", "مطاردة", "هروب", "سريع", "أكشن", "قتال") -> Triple(
                "تتحول الكاميرا إلى تتبع يدوي سريع؛ تنقلب المقاعد وتنقطع الإضاءة للحظات متلاحقة وسط اندفاع متوتر عبر الممر.",
                "صوت متسارع:\nمن البوابة الجانبية… الآن قبل أن تُغلق!",
                " + قطع مونتاجي إيقاعي ومؤثرات احتكاك وإيقاع طبول حي."
            )
            lower.containsAny("عاطف", "حزن", "دموع", "حب", "رومانس", "حنين", "وداع") -> Triple(
                "تتباطأ حركة الكاميرا مع اقتراب ناعم من العينين؛ يلين الضوء الجانبي ليعكس هشاشة اللحظة وثقل الذاكرة.",
                "بهمس دافئ:\nلو عاد بنا الوقت إلى البداية… كنتُ سأختار أن ألقاك مجدداً.",
                " + نغمة بيانو منفردة مع وتريات خفيفة متلاشية."
            )
            lower.containsAny("مطر", "عاصفة", "ريح", "ليل", "ضباب", "إضاءة", "ظلام") -> Triple(
                "ينهمر رذاذ خفيف يكسر انعكاسات الضوء على الأسطح، وتنزلق خيوط ضباب كثيفة تضاعف عمق الكادر.",
                "همس وسط الضجيج:\nحتى السماء تشهد على هذه الليلة.",
                " + طبقة صوت مطر خفيف ووميض إضاءة متقطع."
            )
            else -> Triple(
                "تتوقف الحركة لبرهة محسوبة بينما تعيد الكاميرا تأطير الشخصيات لتجسيد توجيه المخرج: «$instruction».",
                "وقفة درامية:\nتتبادل الشخصيات نظرة سريعة تختصر ما لا يُقال استجابةً لتوجيه ($instruction).",
                " + تعديل تدريجي في التباين اللوني وعمق الصوت المحيطي."
            )
        }

        return scene.copy(
            actionDescription = "${scene.actionDescription}\n\n[تطوير محلي]: $actionAdd",
            dialogueBlock = "${scene.dialogueBlock}\n\n$dialogueAdd",
            lightingAndAudioCue = "${scene.lightingAndAudioCue}$cueAdd"
        )
    }

    override suspend fun requestConceptVisual(
        imagePrompt: String,
        aspectRatio: String
    ): VisualGenerationOutcome {
        delay(180)
        return VisualGenerationOutcome.RequiresFirebase(
            "الوضع المحلي يعمل دون اتصال بالشبكة ولا يولّد صوراً حية. يمكنك نسخ الموجه البصري أعلاه أو إرفاق صورة مرجعية من جهازك مباشرة."
        )
    }

    private fun extractKeywords(prompt: String): List<String> {
        return prompt
            .split(Regex("[\\s،؛؟!.,:;()\\[\\]«»\"'\\-–—/]+"))
            .map { it.trim() }
            .filter { token -> token.length >= 3 && token.lowercase() !in STOP_WORDS }
            .distinct()
            .take(4)
    }

    private fun buildTitleHook(keywords: List<String>, fallback: String): String {
        val joined = keywords.take(2).joinToString(" و")
        return when {
            joined.length in 3..26 -> joined
            else -> fallback.take(24).trim().trimEnd('…')
        }
    }

    private fun String.containsAny(vararg needles: String): Boolean =
        needles.any { this.contains(it) }

    private fun selectGenreBlueprint(genre: String, seed: Int): GenreBlueprint {
        val useAlt = seed % 2 == 1
        return when (genre) {
            "خيال علمي" -> GenreBlueprint(
                titlePrefix = if (useAlt) "إشارة المدار" else "صدى المدار",
                styleEnglish = "sleek sci-fi",
                palette = "كحلي فضائي عميق (#0B132B)، ذهب كهرماني بارد (#E6B85C)، وهج أزرق سماوي (#4EA8DE)، رمادي تيتانيوم (#3A475C)",
                musicStyle = "أوركسترا هجينة مع آلات سينث تناظرية (72 BPM)، نبض باس عميق يتصاعد عند الكشف",
                lensNote = "عدسات أنا مورفيك 40mm و75mm بوهج أفقي دافئ",
                soundNotes = "طنين أجهزة خافت، همس ضغط الهواء في الممرات، ورنين رقمي ناعم يتكرر عند ظهور {motif}.",
                hero = CharacterSeed(
                    name = "نديم الخوري",
                    role = "مهندس أنظمة / البطل",
                    archetype = "المستكشف الشغوف بالحقيقة",
                    appearance = "نظرة هادئة مركزة، بدلة مهام داكنة متآكلة قليلاً عند الكتفين، وندبة صغيرة قرب الحاجب.",
                    wardrobe = "بدلة ميدانية بلون الجرافيت، قارئ بيانات معصمي، شريحة ذاكرة عتيقة.",
                    promptCue = "intense Arab sci-fi systems engineer in dark graphite flight jacket"
                ),
                ally = CharacterSeed(
                    name = "سلمى الدباغ",
                    role = "عالمة إشارات / الشريكة",
                    archetype = "المحللة الحاسمة",
                    appearance = "حضور واثق، نظارة شفافة تعكس أطياف البيانات، وحركة سريعة منظمة.",
                    wardrobe = "سترة مخبرية عملية بلون الكحلي والنحاسي، جهاز فك تشفير محمول.",
                    promptCue = "confident Arab female astrophysicist with subtle visor reflections"
                ),
                antagonist = CharacterSeed(
                    name = "المشرف كنان",
                    role = "قائد البروتوكول / الخصم",
                    archetype = "الحارس البارد للنظام",
                    appearance = "وقفة مستقيمة بلا انفعال، معطف رسمي هندسي، ونبرة صوت متزنة تثير القلق.",
                    wardrobe = "رداء قيادة أسود بشريط ذهبي رفيع، مفتاح عزل مركزي.",
                    promptCue = "stern futuristic commander silhouette with minimalist geometric high collar"
                ),
                primaryEnv = EnvSeed(
                    name = "مرصد الأرشيف المداري",
                    weather = "سكون فضائي — صقيع خفيف على النوافذ البانورامية",
                    lighting = "إضاءة زرقاء باردة تتقاطع مع شعاع كهرماني من وحدة التشغيل المركزية",
                    details = "خزانات بيانات زجاجية شاهقة، أرضية معدنية عاكسة، ونافذة واسعة تطل على أفق كوكبي معتم.",
                    promptCue = "vast dark orbital archive observatory with glass data monoliths and glowing horizon"
                ),
                secondaryEnv = EnvSeed(
                    name = "جسر التحام المحطة",
                    weather = "فجر اصطناعي — بخار تبريد يتصاعد ببطء",
                    lighting = "تباين حاد بين مصابيح التحذير الكهرمانية وظلام الهيكل المعدني",
                    details = "ممر أسطواني معلق محاط بالأسلاك الضوئية وأبواب الضغط الثقيلة.",
                    promptCue = "suspended industrial sci-fi docking bridge filled with soft mist and amber warning lights"
                ),
                climaxLocation = "نواة المفاعل المعرفي",
                scene1Cue = "إضاءة زرقاء باردة (5600K) + نبض سونار خافت يتباطأ مع الهمس.",
                scene2Cue = "لقطة مضادة للإضاءة (Silhouette) + تصاعد تدريجي لطبقة السينث.",
                scene3Cue = "قطع مفاجئ على فراغ صامت ثم موجة أوركسترالية واسعة.",
                shot1Sfx = "طنين محطة بعيد + صدى خطوات على معدن",
                shot3Sfx = "صفير هواء مضغوط + ارتجاج معدني خافت"
            )
            "ملحمة تاريخية" -> GenreBlueprint(
                titlePrefix = if (useAlt) "حارس الرمال" else "تاج الرمال والضوء",
                styleEnglish = "epic historical drama",
                palette = "برونز عتيق (#8C6623)، رمال ذهبية (#D4A359)، ظل فحمي دافئ (#15120E)، نيلي أندلسي (#1F3347)",
                musicStyle = "عود منفرد وتشيللو عميق مع طبول إيقاعية خافتة (66 BPM) ومقام شرقي متصاعد",
                lensNote = "لقطات واسعة 24mm للعمارة والصحراء و50mm دافئة للملامح",
                soundNotes = "حفيف الريح بين الأقواس الحجرية، طقطقة المشاعل، وهمس الأقمشة المنسوجة حول {motif}.",
                hero = CharacterSeed(
                    name = "زيد الأندلسي",
                    role = "ناسخ ومستكشف / البطل",
                    archetype = "الباحث المثقل بالعهود",
                    appearance = "ملامح سمراء حادة، آثار حبر قديم على أصابعه، وعينان تقرآن الصمت.",
                    wardrobe = "عباءة صوفية داكنة بحواف برونزية، جعبة مخطوطات جلدية، خاتم نحاسي.",
                    promptCue = "noble historical Arab scholar in weathered dark wool cloak with warm torchlight"
                ),
                ally = CharacterSeed(
                    name = "ياسمين القرطبي",
                    role = "أمينة الخزانة / الشريكة",
                    archetype = "الحكيمة الجريئة",
                    appearance = "حضور هادئ مهيب، وشاح نيلي مطرز بخيوط ذهبية دقيقة، ونظرة فاحصة.",
                    wardrobe = "رداء تقليدي عملي بلون الفحم والنيلي، مصباح زيت نحاسي صغير.",
                    promptCue = "regal historical Arab woman archivist wearing deep indigo and subtle gold embroidery"
                ),
                antagonist = CharacterSeed(
                    name = "الوزير منذر",
                    role = "الخصم / صاحب النفوذ",
                    archetype = "المهندس الصارم للسلطة",
                    appearance = "لحية مشذبة بعناية، ظل يخفي نصف وجهه خلف الأعمدة، وابتسامة هادئة لا تصل لعينيه.",
                    wardrobe = "قفطان مخملي قاتم، عصا خشبية مطعّمة بالعاج والنحاس.",
                    promptCue = "imposing historical vizier emerging from arched shadow, dramatic chiaroscuro candlelight"
                ),
                primaryEnv = EnvSeed(
                    name = "قاعة الخزانة الكبرى",
                    weather = "ليل ساكن — نسيم صحراوي دافئ يمر عبر النوافذ المشبّكة",
                    lighting = "أشعة فوانيس نحاسية دافئة تتراقص وسط ظلال مخملية عميقة",
                    details = "أقواس حجرية مزدوجة، رفوف أرز عتيقة، وبركة رخامية تعكس ضوء الشموع.",
                    promptCue = "grand medieval Arab library hall with soaring stone arches, cedar shelves, warm golden lanterns"
                ),
                secondaryEnv = EnvSeed(
                    name = "فناء القلعة المرتفعة",
                    weather = "فجر صافٍ — غبار ذهبي ناعم يطفو في الهواء",
                    lighting = "تباين شاعري بين زرقة الفجر الأولى وضوء الشروق البرونزي",
                    details = "شرفات حجرية محفورة، رايات تتحرك مع الريح، وإطلالة واسعة على تلال بعيدة.",
                    promptCue = "ancient desert fortress courtyard at dawn, carved stone battlements, golden morning haze"
                ),
                climaxLocation = "قبو الختم القديم",
                scene1Cue = "إضاءة مصابيح زيتية دافئة (2800K) + تقاسيم عود منفردة خافتة.",
                scene2Cue = "ضوء فجر مائل وظلال ممتدة + تصاعد طبول بعيدة.",
                scene3Cue = "سكون كامل لحظة الحسم ثم اندفاع أوركسترالي مقامي مهيب.",
                shot1Sfx = "طقطقة نار المشاعل + صدى خطوات على الرخام",
                shot3Sfx = "صفير ريح الصباح + رفرفة أقمشة الرايات"
            )
            "غموض نوار" -> GenreBlueprint(
                titlePrefix = if (useAlt) "ملف المنتصف" else "ظلال المنتصف",
                styleEnglish = "neo-noir mystery",
                palette = "رمادي دخاني (#141519)، ضوء صوديوم كهرماني (#E6B85C)، حبر قرمزي (#7B2C32)، أسفلت رطب (#2E323B)",
                musicStyle = "ساكسفون خافت وبيانو متقطع مع إيقاع جاز بطيء (80 BPM)",
                lensNote = "إضاءة Chiaroscuro عالية التباين مع عدسة 35mm قريبة",
                soundNotes = "صوت مطر متواصل على الزجاج، صدى سيارات بعيدة، وتكتكة ساعة تشتد عند ذكر {motif}.",
                hero = CharacterSeed(
                    name = "كريم الشهابي",
                    role = "محقق خاص / البطل",
                    archetype = "العارف بخبايا المدينة",
                    appearance = "وجه مرهق تحكي ملامحه سنوات من السهر، معطف مبلل بالمطر، ونظرة لا تفوتها التفاصيل.",
                    wardrobe = "معطف مطري فحمي، دفتر ملاحظات قديم، ساعة جيب متوقفة.",
                    promptCue = "brooding Arab neo-noir detective in wet charcoal trench coat under amber streetlamp"
                ),
                ally = CharacterSeed(
                    name = "نورا الحديدي",
                    role = "صحفية استقصائية / الشريكة",
                    archetype = "الباحثة العنيدة عن الحقيقة",
                    appearance = "أسلوب حاد أنيق، كاميرا فيلم كلاسيكية على كتفها، وابتسامة ساخرة تخفي قلقها.",
                    wardrobe = "سترة صوفية داكنة، وشاح قرمزي خافت، ملف أوراق مصفّرة.",
                    promptCue = "sharp female investigative journalist in vintage dark coat with subtle crimson scarf, rain reflections"
                ),
                antagonist = CharacterSeed(
                    name = "رامي الصامت",
                    role = "وسيط الظل / الخصم",
                    archetype = "العقل المدبّر الهادئ",
                    appearance = "حضور متأنق ومريب، ينكشف دوماً عبر انعكاس زجاج أو دخان خفيف.",
                    wardrobe = "بدلة سوداء محكمة، قفازات جلدية، نظارة داكنة.",
                    promptCue = "mysterious noir mastermind reflected in rain-streaked window, dramatic venetian blind shadows"
                ),
                primaryEnv = EnvSeed(
                    name = "مكتب التحقيقات العلوي",
                    weather = "ليل ماطر — قطرات تنساب على الزجاج المضبّب",
                    lighting = "خطوط ظل الستائر المعدنية مع مصباح مكتب كهرماني وحيد",
                    details = "خزائن ملفات معدنية، لوحة خيوط وصور قديمة، وأرضية خشبية تصدر صريراً خفيفاً.",
                    promptCue = "moody noir detective office at night, venetian blind shadows, single warm desk lamp, rainy window"
                ),
                secondaryEnv = EnvSeed(
                    name = "الزقاق المبلل قرب المحطة",
                    weather = "قبيل الفجر — رذاذ بارد وبخار يتصاعد من الأرض",
                    lighting = "انعكاسات نيون قرمزي وأضواء أعمدة صوديوم ذهبية على الأسفلت",
                    details = "مظلات متاجر مغلقة، سلالم حديدية خارجية، وبرك ماء تعكس السماء الداكنة.",
                    promptCue = "rain-slicked midnight alleyway near train station, amber sodium lamps and faint crimson neon reflections"
                ),
                climaxLocation = "غرفة الأرشيف السفلية",
                scene1Cue = "تباين ظل عالٍ (Low-Key) + صوت مطر على الزجاج ونغمة بيانو منفردة.",
                scene2Cue = "انعكاسات ضوء مبللة + دخول ساكسفون منخفض متوتر.",
                scene3Cue = "انقطاع صوت المطر فجأة ثم وتر درامي طويل يتلاشى.",
                shot1Sfx = "هطول مطر خفيف + تكتكة ساعة حائط",
                shot3Sfx = "وقع خطوات على أسفلت مبلل + صفارة قطار بعيدة"
            )
            "أنمي سينمائي" -> GenreBlueprint(
                titlePrefix = if (useAlt) "شفق السديم" else "بوابة السديم الذهبي",
                styleEnglish = "cinematic anime film",
                palette = "ليلكي ليلي (#1E1930)، شفق ذهبي (#F5D68A)، تركواز مضيء (#4EC28D)، وردي غسقي (#D97C8E)",
                musicStyle = "بيانو عاطفي سريع مع وتريات سينمائية وإيقاع ملحمي متدفق (96 BPM)",
                lensNote = "حركات كاميرا ديناميكية سريعة وزوايا درامية تبرز الحركة والضوء",
                soundNotes = "رنين أجراس هوائية دقيقة، اندفاع رياح سماوية، وتوهج صوتي حالم يرافق {motif}.",
                hero = CharacterSeed(
                    name = "هاني السراج",
                    role = "البطل / حامل الشرارة",
                    archetype = "الحالم العنيد",
                    appearance = "شعر مبعثر مع الريح، عينان لامعتان تعكسان ألوان الشفق، وطاقة حركية عالية.",
                    wardrobe = "سترة سفر داكنة بأزرار ذهبية، حقيبة ظهر جلدية، تعويذة زجاجية مضيئة.",
                    promptCue = "expressive young anime film protagonist looking at golden twilight sky, flowing coat, painterly Makoto Shinkai inspired lighting"
                ),
                ally = CharacterSeed(
                    name = "رين الفجر",
                    role = "المرشدة / الشريكة",
                    archetype = "الحامية الغامضة",
                    appearance = "حركة رشيقة هادئة، وشاح طويل يتطاير مع النسيم، وابتسامة دافئة تخفي سراً.",
                    wardrobe = "معطف ليلكي خفيف بتفاصيل تركوازية، بوصلة قديمة.",
                    promptCue = "cinematic anime heroine standing on windswept rooftop, glowing twilight particles, painterly cel shading"
                ),
                antagonist = CharacterSeed(
                    name = "سادن الغسق",
                    role = "الحارس المعارض / الخصم",
                    archetype = "المتمسك بالزمن المتوقف",
                    appearance = "قناع معدني بسيط وعباءة داكنة تنساب كالظل، وحضور صامت مهيب.",
                    wardrobe = "رداء طويل مطرز برموز نجمية باهتة، مصباح ضباب.",
                    promptCue = "enigmatic anime antagonist in flowing dark starlight cloak, dramatic golden backlight, painted sky"
                ),
                primaryEnv = EnvSeed(
                    name = "محطة السطح فوق الغيوم",
                    weather = "غسق ساحر — شرارات ضوئية تطفو في النسيم",
                    lighting = "مزيج متوهج من الذهب الشفقي والليلكي العميق",
                    details = "برج ساعة قديم، قضبان قطار معلقة، وأعشاب تتمايل فوق حجارة السطح.",
                    promptCue = "breathtaking cinematic anime rooftop train station above the clouds at sunset, golden and violet sky, painterly details"
                ),
                secondaryEnv = EnvSeed(
                    name = "جسر المرايا السماوي",
                    weather = "فجر مرصّع بالنجوم — سحب منخفضة لامعة",
                    lighting = "انعكاسات تركوازية وذهبية تتضاعف على سطح الماء الرقيق",
                    details = "ممر زجاجي طويل يعكس السماء بأكملها تحته، تحفه فوانيس معلقة.",
                    promptCue = "ethereal anime glass bridge reflecting starry twilight sky and turquoise glowing lanterns, ultra detailed"
                ),
                climaxLocation = "قلب القبة النجمية",
                scene1Cue = "توهج عدسة شفقي ناعم + بداية بيانو سريع حالم.",
                scene2Cue = "زاوية سفلية درامية وتطاير جزيئات ضوئية + تصاعد الوتريات.",
                scene3Cue = "انفجار ضوئي أبيض ذهبي مع ذروة موسيقية عاطفية.",
                shot1Sfx = "رنين جرس هوائي + نسيم مرتفع ناعم",
                shot3Sfx = "اندفاع ريح سماوية + صدى رنين بلوري"
            )
            "تشويق وإثارة" -> GenreBlueprint(
                titlePrefix = if (useAlt) "العد التنازلي" else "خيط الخطر",
                styleEnglish = "high-stakes cinematic thriller",
                palette = "فحمي بارد (#111418)، كهرمان تحذيري (#E09F3E)، أخضر فولاذي (#2E5A58)، أحمر إنذار (#B83B3E)",
                musicStyle = "إيقاع نبضي متسارع مع آلات وترية مشدودة وضربات معدنية (104 BPM)",
                lensNote = "عدسات مقربة 50mm و100mm لخلق إحساس بالمراقبة والاختناق",
                soundNotes = "تكتكة إيقاعية متصاعدة، صوت أنفاس قريبة، وتشويش لاسلكي خافت يسبق ظهور {motif}.",
                hero = CharacterSeed(
                    name = "عمر العتيبي",
                    role = "محلل مخاطر / البطل",
                    archetype = "المطارد الباحث عن البراءة",
                    appearance = "يقظة دائمة، نظرة تمسح المخارج تلقائياً، وهندام عملي خالٍ من البهرجة.",
                    wardrobe = "سترة داكنة بسحّاب عالٍ، هاتف مشفّر، بطاقة دخول قديمة.",
                    promptCue = "tense Arab thriller protagonist glancing over shoulder in dim steel-green corridor, 85mm lens"
                ),
                ally = CharacterSeed(
                    name = "دانا المنصور",
                    role = "خبيرة أمن رقمي / الشريكة",
                    archetype = "العقل السريع تحت الضغط",
                    appearance = "هدوء مدهش وسط الفوضى، نظرة حادة، وقرارات خاطفة.",
                    wardrobe = "معطف عملي رمادي داكن، سماعة أذن دقيقة، جهاز لوحي.",
                    promptCue = "focused Arab woman tech specialist in dimly lit control room, warm amber monitor glow"
                ),
                antagonist = CharacterSeed(
                    name = "المجهول 09",
                    role = "المنسّق / الخصم",
                    archetype = "المراقب غير المرئي",
                    appearance = "خطوات هادئة، حضور متخفٍ، ويتحدث دوماً بجمل قصيرة حاسمة.",
                    wardrobe = "معطف أسود بسيط، ساعة كرونوغراف، قناع ظل.",
                    promptCue = "shadowy thriller operative standing behind frosted glass, cold steel-green rim light"
                ),
                primaryEnv = EnvSeed(
                    name = "غرفة المراقبة المهجورة",
                    weather = "ليل خانق — سكون ثقيل في المبنى",
                    lighting = "وهج شاشات أخضر فولاذي مع مصباح طوارئ كهرماني يومض ببطء",
                    details = "صفوف شاشات مطفأة، خرائط معلقة، وكابلات تمتد على أرضية خرسانية.",
                    promptCue = "abandoned concrete security monitoring room, flickering amber emergency light, dark steel-green tones"
                ),
                secondaryEnv = EnvSeed(
                    name = "سطح مرآب المدينة",
                    weather = "فجر ضبابي — هواء بارد سريع",
                    lighting = "أضواء كاشفة بعيدة تخترق الضباب الرمادي",
                    details = "أعمدة خرسانية، خطوط صفراء باهتة، وإطلالة على أفق المدينة المستيقظة.",
                    promptCue = "foggy urban parking garage rooftop at pre-dawn, distant harsh floodlights, moody thriller cinematography"
                ),
                climaxLocation = "قبو الخوادم المحصّن",
                scene1Cue = "إضاءة فولاذية باردة + تكتكة إيقاعية منخفضة لا تتوقف.",
                scene2Cue = "انتقال سريع بين الظل والنور الكاشف + تصاعد النبض.",
                scene3Cue = "سكون خاطف قبل قفل الباب ثم ضربة أوركسترالية حادة.",
                shot1Sfx = "أزيز كهربائي خافت + تنفس قريب",
                shot3Sfx = "ريح باردة + صوت محرك بعيد يقترب"
            )
            "فانتازيا" -> GenreBlueprint(
                titlePrefix = if (useAlt) "مملكة الصدى" else "عرش الضوء القديم",
                styleEnglish = "dark luxury fantasy",
                palette = "أوبسيديان زمردي (#0C1B18)، ذهب ملكي (#E6B85C)، زمرد غامض (#3C9D78)، بنفسجي عتيق (#4A355B)",
                musicStyle = "جوقة همس خافتة وهارب سلتيك مع وتريات عميقة (68 BPM)",
                lensNote = "عدسات واسعة 21mm للعوالم السحرية و50mm بإضاءة ناعمة متوهجة",
                soundNotes = "همهمة بلورات قديمة، حفيف أوراق غابة مضيئة، ورنين سحري هادئ يلتف حول {motif}.",
                hero = CharacterSeed(
                    name = "فارس الكنان",
                    role = "حارس الشعلات / البطل",
                    archetype = "الوريث المتردد",
                    appearance = "وقفة متأهبة، عيون تعكس بريق الذهب، وعباءة تحمل آثار رحلات طويلة.",
                    wardrobe = "رداء داكن مزخرف بنقوش برونزية، فانوس منطفئ، قلادة من حجر الزمرد.",
                    promptCue = "heroic fantasy wanderer holding ancient unlit bronze lantern, emerald and gold ambient glow, dark luxury cinema"
                ),
                ally = CharacterSeed(
                    name = "أروى الساحرة",
                    role = "قارئة النجوم / الشريكة",
                    archetype = "العرافة الهادئة",
                    appearance = "حضور أثيري، حركة متزنة، وإكليل نحاسي بسيط يلمع في العتمة.",
                    wardrobe = "عباءة زمردية داكنة، كتاب نقوش، عصا خشبية ملتفة.",
                    promptCue = "ethereal fantasy seer woman in deep emerald velvet cloak, subtle golden runes floating in air"
                ),
                antagonist = CharacterSeed(
                    name = "ملك الرماد",
                    role = "سيد الظل / الخصم",
                    archetype = "الطاغية المنفي",
                    appearance = "تاج من حديد داكن، عباءة تتطاير كالدخان، وصوت يرنّ كالصدى في كهف.",
                    wardrobe = "درع سبج أسود، صولجان كهرماني متصدّع.",
                    promptCue = "towering dark fantasy ruler wearing jagged obsidian crown, glowing amber cracks, dramatic volumetric fog"
                ),
                primaryEnv = EnvSeed(
                    name = "معبد الجذور المضيئة",
                    weather = "ليل مسحور — ضباب زمردي ينساب فوق الحجر",
                    lighting = "أشعة ذهبية تخترق القبة المفتوحة وسط توهج عروق الشجر",
                    details = "أعمدة حجرية تحيط بها جذور عملاقة متشابكة، ومذبح دائري محفور بالرموز.",
                    promptCue = "ancient underground fantasy temple wrapped in glowing emerald roots, golden moonlight shafts, epic scale"
                ),
                secondaryEnv = EnvSeed(
                    name = "جسر الحجر المكسور",
                    weather = "فجر غائم — رماد ذهبي يتساقط ببطء",
                    lighting = "شفق بنفسجي وذهبي ينعكس على السحب الكثيفة في الأسفل",
                    details = "قوس حجري شاهق فوق وادٍ سحيق، تحرسه تماثيل عتيقة صامتة.",
                    promptCue = "colossal broken stone bridge spanning misty abyss, towering ancient statues, violet and gold dawn sky"
                ),
                climaxLocation = "قاعة الشعلة الأولى",
                scene1Cue = "توهج زمردي ناعم + وتر هارب منفرد وهمس جوقة بعيدة.",
                scene2Cue = "ضباب كثيف وإضاءة خلفية ذهبية + طبول عميقة بطيئة.",
                scene3Cue = "سكون ساحر ثم اشتعال موسيقي ملحمي بالجوقة والوتريات.",
                shot1Sfx = "رنين بلوري هادئ + قطرات ماء في كهف واسع",
                shot3Sfx = "رياح وادٍ عميق + صدى حجر يتشقق"
            )
            else -> GenreBlueprint(
                titlePrefix = if (useAlt) "حكاية النور" else "أفق من نور",
                styleEnglish = "prestige dramatic cinema",
                palette = "أوبسيديان داكن (#09090D)، ذهب مصقول (#E6B85C)، عاج دافئ (#F7F3EA)، برونز هادئ (#8C6623)",
                musicStyle = "بيانو حميمي مع وتريات متدرجة وتصميم صوتي يبرز الصمت والهمس (70 BPM)",
                lensNote = "تصوير طبيعي قريب بعدسات 35mm و85mm بعمق ميدان ضحل",
                soundNotes = "طبقات صوتية دافئة: همس الرياح، تفاصيل الخطوات والأنفاس، وصمت مفاجئ يسبق الكشف عن {motif}.",
                hero = CharacterSeed(
                    name = "طارق المنصور",
                    role = "البطل / المحرك الرئيسي",
                    archetype = "الباحث المثقل بالسر",
                    appearance = "ملامح حادة، نظرة مركزة تتتبع التفاصيل، معطف داكن بتفاصيل نحاسية عتيقة.",
                    wardrobe = "معطف صوفي داكن، ساعة جيب متوقفة عند لحظة الحدث، مفكرة جلدية.",
                    promptCue = "intense Arab protagonist in dark tailored coat, warm golden rim lighting, obsidian background"
                ),
                ally = CharacterSeed(
                    name = "ليلى الساهر",
                    role = "الشريكة / الحارسة",
                    archetype = "الحكيمة الحاسمة",
                    appearance = "حضور هادئ، وشاح داكن مطرز بخيوط ذهبية خافتة، تعبيرات تقرأ ما وراء الكلمات.",
                    wardrobe = "رداء عملي أنيق بلون الفحم والبرونز، مفتاح رمزي قديم.",
                    promptCue = "mysterious poised Arab woman strategist, warm amber chiaroscuro lighting, dark velvet and gold accents"
                ),
                antagonist = CharacterSeed(
                    name = "سليم الواقدي",
                    role = "الخصم / القوة المعارضة",
                    archetype = "المهندس البارد",
                    appearance = "وقفة متزنة، ظل يخفي نصف وجهه دائماً، نبرة صوت هادئة ومقلقة.",
                    wardrobe = "سترة هندسية داكنة عالية الياقة، عدسة فحص معدنية.",
                    promptCue = "composed antagonist silhouette emerging from shadow, golden slit light across eyes"
                ),
                primaryEnv = EnvSeed(
                    name = "القاعة المركزية للذاكرة",
                    weather = "ليل ساكن — ضباب خفيف ينساب على الأرضية الحجرية",
                    lighting = "أشعة كهرمانية تخترق السقف المرتفع وسط ظلام مخملي كثيف",
                    details = "أعمدة شاهقة من البازلت الأسود، نقوش ضوئية خافتة، وانعكاسات مائية تمنح عمقاً مضاعفاً للإطار.",
                    promptCue = "vast obsidian hall with towering basalt pillars and golden volumetric light beams"
                ),
                secondaryEnv = EnvSeed(
                    name = "الممر المعلق فوق الهاوية",
                    weather = "فجر بارد — غيوم ذهبية منخفضة",
                    lighting = "تباين حاد بين برودة الزرقة الفجرية ودفء المصابيح النحاسية",
                    details = "جسر معدني ضيق يربط بين برجين قديمين، مع تفاصيل دقيقة تهتز مع الريح.",
                    promptCue = "narrow suspended bridge at twilight, warm lantern glow against deep obsidian mist"
                ),
                climaxLocation = "قلب القاعة المضيئة",
                scene1Cue = "إضاءة جانبية ذهبية حادة (4000K) + خفض الموسيقى إلى نبض تشيللو منفرد.",
                scene2Cue = "لقطة مضادة للإضاءة (Silhouette) + تصاعد الإيقاع الأوركسترالي.",
                scene3Cue = "قطع مفاجئ على الصمت التام ثم انفجار موسيقي مهيب.",
                shot1Sfx = "صدى رياح خفيف + نغمة أورغان منخفضة",
                shot3Sfx = "صفير رياح + صرير معدن خافت"
            )
        }
    }

    private data class CharacterSeed(
        val name: String,
        val role: String,
        val archetype: String,
        val appearance: String,
        val wardrobe: String,
        val promptCue: String
    )

    private data class EnvSeed(
        val name: String,
        val weather: String,
        val lighting: String,
        val details: String,
        val promptCue: String
    )

    private data class GenreBlueprint(
        val titlePrefix: String,
        val styleEnglish: String,
        val palette: String,
        val musicStyle: String,
        val lensNote: String,
        val soundNotes: String,
        val hero: CharacterSeed,
        val ally: CharacterSeed,
        val antagonist: CharacterSeed,
        val primaryEnv: EnvSeed,
        val secondaryEnv: EnvSeed,
        val climaxLocation: String,
        val scene1Cue: String,
        val scene2Cue: String,
        val scene3Cue: String,
        val shot1Sfx: String,
        val shot3Sfx: String
    )

    companion object {
        val ALL_GENRES = listOf(
            "دراما ملحمية",
            "خيال علمي",
            "ملحمة تاريخية",
            "غموض نوار",
            "أنمي سينمائي",
            "تشويق وإثارة",
            "فانتازيا"
        )

        private val STOP_WORDS = setOf(
            "في", "من", "على", "إلى", "الى", "عن", "مع", "بعد", "قبل", "بين", "تحت", "فوق",
            "أن", "ان", "إن", "التي", "الذي", "الذين", "اللواتي", "هذا", "هذه", "ذلك", "تلك",
            "هو", "هي", "هم", "هن", "نحن", "أنت", "كان", "كانت", "يكون", "تكون", "ليس",
            "عند", "عندما", "حيث", "كيف", "لماذا", "ماذا", "كل", "بعض", "غير", "فقط",
            "أو", "او", "ثم", "لكن", "حتى", "منذ", "خلال", "عبر", "حول", "أمام", "وراء",
            "يكتشف", "يعثر", "يجد", "يحاول", "تبحث", "يبحث", "تحمل", "يحمل", "تفتح", "يفتح",
            "the", "and", "for", "with", "that", "this", "from", "into", "about"
        )
    }
}
