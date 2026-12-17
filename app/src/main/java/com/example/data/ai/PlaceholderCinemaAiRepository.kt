package com.example.data.ai

import com.example.data.local.CharacterProfileEntity
import com.example.data.local.FilmProjectEntity
import com.example.data.local.ScriptSceneEntity
import com.example.data.local.StoryboardShotEntity
import com.example.data.local.WorldEnvironmentEntity
import kotlinx.coroutines.delay

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Returns clearly labeled sample production bibles tailored to the user's seed prompt
 * without making direct Gemini REST calls or embedding API keys.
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
        val shortSeed = cleanPrompt.take(48).let {
            if (cleanPrompt.length > 48) "$it…" else it
        }

        onStageProgress("تحليل البذرة القصصية وصياغة الرؤية الإخراجية…")
        delay(350)

        onStageProgress("بناء ملفات الشخصيات والعوالم البصرية…")
        delay(350)

        onStageProgress("كتابة مشاهد السيناريو وقائمة اللقطات…")
        delay(350)

        val (titlePrefix, palette, musicStyle, lensNote) = when (genre) {
            "خيال علمي" -> Quadruple(
                "صدى المدار",
                "كحلي فضائي عميق (#0B132B)، ذهب كهرماني بارد (#E6B85C)، وهج أزرق سماوي (#4EA8DE)",
                "أوركسترا هجينة مع آلات سينث التناظرية (72 BPM)، نبض باس عميق يتصاعد عند الكشف",
                "عدسات أنا مورفيك 40mm و 75mm بوهج أفقي دافئ"
            )
            "ملحمة تاريخية" -> Quadruple(
                "تاج الرمال والضوء",
                "برونز عتيق (#8C6623)، رمال ذهبية (#D4A359)، ظل فحمي دافئ (#15120E)",
                "عود منفرد وتشيللو عميق مع طبول حرب خافتة (66 BPM) وإيقاع مقامي متصاعد",
                "لقطات واسعة 24mm للمعارك والعمارة و50mm دافئة للملامح"
            )
            "غموض نوار" -> Quadruple(
                "ظلال المنتصف",
                "رمادي دخاني (#141519)، ضوء صوديوم كهرماني (#E6B85C)، حبر قرمزي (#7B2C32)",
                "ساكسفون خافت وبيانو متقطع مع صوت مطر وإسفلت (80 BPM)",
                "إضاءة Chiaroscuro عالية التباين مع عدسة 35mm قريبة"
            )
            "أنمي سينمائي" -> Quadruple(
                "بوابة السديم الذهبي",
                "ليلكي ليلي (#1E1930)، شفق ذهبي (#F5D68A)، تركواز مضيء (#4EC28D)",
                "بيانو عاطفي سريع مع وتريات يابانية وإيقاع سينمائي ملحمي (96 BPM)",
                "حركات كاميرا ديناميكية سريعة وإطارات مائلة لإبراز الحركة"
            )
            else -> Quadruple(
                "أفق من نور",
                "أوبسيديان داكن (#09090D)، ذهب مصقول (#E6B85C)، عاج دافئ (#F7F3EA)",
                "بيانو حميمي مع وتريات متدرجة وتصميم صوتي يبرز الصمت والهمس (70 BPM)",
                "تصوير طبيعي قريب بعدسات 35mm و85mm بعمق ميدان ضحل"
            )
        }

        val project = FilmProjectEntity(
            title = "$titlePrefix: ${shortSeed.take(26)} [نموذج تجريبي]",
            originalPrompt = cleanPrompt,
            genre = genre,
            aspectRatio = aspectRatio,
            logline = "[معاينة تجريبية] انطلاقاً من فكرة «$shortSeed»، يجد البطل نفسه أمام تحدٍ يقلب موازين عالمه، في رحلة تجمع بين الكشف البصري والصراع الإنساني.",
            synopsis = "[نموذج إنتاج تجريبي — يتطلب التوليد الحي تفعيل Firebase AI Logic]\n\n" +
                "تدور الأحداث حول نواة الفكرة التي همست بها: «$cleanPrompt». تبدأ القصة بلحظة سكون مشحونة تكشف هشاشة التوازن القائم، قبل أن تتكشف خيوط السر تدريجياً عبر ثلاثة فصول متصاعدة الإيقاع، تنتهي باختيار مصيري يعيد تشكيل العالم.",
            visualDirection = "نسبة العرض $aspectRatio مع تكوين بصري يعتمد على التناظر المعماري، واستخدام $lensNote لفصل الشخصيات عن الخلفية ومنح كل إطار طابعاً ملحمياً.",
            colorPaletteSummary = palette,
            musicDirection = musicStyle,
            soundDesignNotes = "طبقات صوتية متعددة: همس الرياح/الفضاء في الخلفية، تضخيم أصوات الخطوات والنبض قبل الذروة، وصمت مفاجئ يسبق الحوار المحوري.",
            isSamplePreview = true
        )

        val characters = listOf(
            CharacterProfileEntity(
                projectId = 0,
                name = "طارق المنصور",
                role = "البطل / المحرك الرئيسي",
                archetype = "الباحث المثقل بالسر",
                appearance = "ملامح حادة، نظرة مركزة تتتبع التفاصيل، معطف داكن بتفاصيل نحاسية عتيقة.",
                motivation = "البحث عن الحقيقة المرتبطة بـ«$shortSeed» قبل فوات الأوان.",
                wardrobeAndProps = "معطف صوفي داكن، ساعة جيب متوقفة عند لحظة الحدث، مفكرة جلدية.",
                imagePrompt = "Cinematic character portrait, dramatic obsidian and warm golden rim lighting, intense Arab protagonist in dark tailored coat, $genre aesthetic, 85mm lens, ultra detailed"
            ),
            CharacterProfileEntity(
                projectId = 0,
                name = "ليلى الساهر",
                role = "الشريكة / الحارسة",
                archetype = "الحكيمة الحاسمة",
                appearance = "حضور هادئ، وشاح داكن مطرز بخيوط ذهبية خافتة، تعبيرات تقرأ ما وراء الكلمات.",
                motivation = "حماية التوازن ومنع تكرار خطأ الماضي.",
                wardrobeAndProps = "رداء عملي أنيق بلون الفحم والبرونز، مفتاح رمزي قديم.",
                imagePrompt = "Cinematic portrait of mysterious strategist woman, warm amber chiaroscuro lighting, dark velvet and subtle gold accents, $genre style, film grain"
            ),
            CharacterProfileEntity(
                projectId = 0,
                name = "النديم الصامت",
                role = "الخصم / القوة المعارضة",
                archetype = "المهندس البارد",
                appearance = "وقفة متزنة، ظل يخفي نصف وجهه دائماً، نبرة صوت هادئة ومقلقة.",
                motivation = "السيطرة على نتائج الفكرة وتحويلها إلى نظام صارم بلا استثناء.",
                wardrobeAndProps = "سترة هندسية داكنة عالية الياقة، عدسة فحص معدنية.",
                imagePrompt = "Cinematic antagonist silhouette emerging from shadow, golden slit light across eyes, luxury dark $genre film still"
            )
        )

        val environments = listOf(
            WorldEnvironmentEntity(
                projectId = 0,
                name = "القاعة المركزية للذاكرة",
                eraAndWeather = "ليل ساكن — ضباب خفيف ينساب على الأرضية الحجرية",
                lightingMood = "أشعة كهرمانية تخترق السقف المرتفع وسط ظلام مخملي كثيف",
                architecturalDetails = "أعمدة شاهقة من البازلت الأسود، نقوش ضوئية خافتة، وانعكاسات مائية تمنح عمقاً مضاعفاً للإطار.",
                imagePrompt = "Wide cinematic concept art of vast obsidian hall with towering pillars and golden volumetric light beams, $genre atmosphere, aspect ratio $aspectRatio"
            ),
            WorldEnvironmentEntity(
                projectId = 0,
                name = "الممر المعلق فوق الهاوية",
                eraAndWeather = "فجر بارد — غيوم ذهبية منخفضة",
                lightingMood = "تباين حاد بين برودة الزرقة الفجرية ودفء المصابيح النحاسية",
                architecturalDetails = "جسر معدني ضيق يربط بين برجين قديمين، مع تفاصيل ميكانيكية دقيقة تهتز مع الريح.",
                imagePrompt = "Atmospheric film environment concept art, narrow suspended bridge at twilight, warm lantern glow against deep obsidian mist, $genre"
            )
        )

        val scenes = listOf(
            ScriptSceneEntity(
                projectId = 0,
                sceneNumber = 1,
                heading = "داخلي / القاعة المركزية — ليل",
                actionDescription = "تنزلق الكاميرا ببطء فوق الأرضية الداكنة لتكشف «طارق» واقفاً وسط القاعة. يفتح المفكرة الجلدية بينما يرتد صدى خطوات بطيئة من الممر البعيد، تجسيداً لفكرة: $cleanPrompt.",
                dialogueBlock = "طارق (بهمس متوتر):\nكل ما ظنناه أسطورة… كان ينتظر من يجرؤ على قراءته.\n\nليلى (من الظل):\nالقراءة سهلة يا طارق، الأصعب هو ما ستفعله بعد أن تعرف.",
                lightingAndAudioCue = "إضاءة جانبية ذهبية حادة (4000K) + خفض الموسيقى إلى نبض تشيللو منفرد."
            ),
            ScriptSceneEntity(
                projectId = 0,
                sceneNumber = 2,
                heading = "خارجي / الممر المعلق — فجر",
                actionDescription = "الرياح تعصف بالمعاطف فوق الجسر. يتقدم «النديم» بخطوات محسوبة نحو المنتصف، وتتحول السماء خلفه إلى شريط من الذهب والدخان.",
                dialogueBlock = "النديم:\nالعالم لا يحتاج قصة جديدة… بل يحتاج من يغلق الكتاب.\n\nطارق:\nإذا أغلقتَ الخيال، لم يبقَ لنا سبب لنستيقظ غداً.",
                lightingAndAudioCue = "لقطة مضادة للإضاءة (Silhouette) + تصاعد الإيقاع الأوركسترالي."
            ),
            ScriptSceneEntity(
                projectId = 0,
                sceneNumber = 3,
                heading = "داخلي / قلب الآلة — لحظة التحول",
                actionDescription = "تقترب العدسة من عينَي طارق وهو يضع المفتاح الرمزي في مكانه. ينفجر ضوء دافئ يغمر الإطار تدريجياً ليحول الظلام إلى لوحة حية.",
                dialogueBlock = "ليلى (صوت خارج الإطار):\nالآن… تبدأ الحكاية الحقيقية.",
                lightingAndAudioCue = "قطع مفاجئ على الصمت التام ثم انفجار موسيقي مهيب."
            )
        )

        val shots = listOf(
            StoryboardShotEntity(
                projectId = 0,
                shotNumber = "SH-01",
                sceneRef = "مشهد 1",
                framingAndLens = "لقطة تأسيسية واسعة • 24mm",
                cameraMovement = "تتبع علوي بطيء (Crane Down)",
                visualAction = "كشف القاعة المظلمة بالكامل مع خيط نور ذهبي يسقط على طارق في المنتصف.",
                audioSfx = "صدى رياح خفيف + نغمة أورغان منخفضة",
                durationSeconds = 7,
                imagePrompt = "Extreme wide establishing shot, lone figure in vast dark hall illuminated by single golden beam, $aspectRatio anamorphic cinema still"
            ),
            StoryboardShotEntity(
                projectId = 0,
                shotNumber = "SH-02",
                sceneRef = "مشهد 1",
                framingAndLens = "لقطة قريبة جداً (ECU) • 85mm",
                cameraMovement = "ثابتة بعمق ميدان ضحل",
                visualAction = "تفاصيل أصابع طارق تقلب الصفحة الأولى والغبار يتطاير في شعاع الضوء.",
                audioSfx = "حفيف ورق مكبّر + دقات قلب بطيئة",
                durationSeconds = 4,
                imagePrompt = "Extreme close up of hands opening ancient leather journal in dust motes and warm amber light, shallow depth of field, 85mm"
            ),
            StoryboardShotEntity(
                projectId = 0,
                shotNumber = "SH-03",
                sceneRef = "مشهد 2",
                framingAndLens = "لقطة متوسطة منخفضة • 35mm",
                cameraMovement = "انزلاق جانبي (Dolly Track)",
                visualAction = "ظهور ليلى وطارق على حافة الجسر المعلق في مواجهة ظلال النديم.",
                audioSfx = "صفير رياح + صرير معدن خافت",
                durationSeconds = 6,
                imagePrompt = "Medium low-angle shot on suspended misty bridge at dawn, dramatic tension between silhouettes, warm amber lamps"
            ),
            StoryboardShotEntity(
                projectId = 0,
                shotNumber = "SH-04",
                sceneRef = "مشهد 2",
                framingAndLens = "لقطة فوق الكتف (OTS) • 50mm",
                cameraMovement = "اهتزاز سينمائي طفيف (Handheld)",
                visualAction = "حوار المواجهة والتركيز ينتقل (Rack Focus) من وجه النديم إلى يد طارق.",
                audioSfx = "تصاعد وتريات متوتر",
                durationSeconds = 5,
                imagePrompt = "Over-the-shoulder cinematic shot, tense confrontation on bridge, rack focus, golden rim light, $genre"
            ),
            StoryboardShotEntity(
                projectId = 0,
                shotNumber = "SH-05",
                sceneRef = "مشهد 3",
                framingAndLens = "لقطة ختامية صاعدة • 40mm Anamorphic",
                cameraMovement = "تراجع للخلف مع صعود (Pull Back & Tilt Up)",
                visualAction = "غمر الشاشة بالضوء الذهبي مع تحرر الطاقة البصرية للعالم الجديد.",
                audioSfx = "صمت ثم ذروة موسيقية سينمائية",
                durationSeconds = 8,
                imagePrompt = "Climactic anamorphic shot, blinding warm golden energy illuminating dark futuristic chamber, epic cinema finale"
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
        delay(350)
        val instruction = directorInstruction.trim()
        val updatedAction = buildString {
            append(scene.actionDescription)
            append("\n\n[تطوير تجريبي وفق توجيه المخرج: «$instruction» — يتطلب الذكاء الحي تفعيل Firebase AI Logic]")
        }
        val updatedDialogue = buildString {
            append(scene.dialogueBlock)
            append("\n\n[إضافة تجريبية]: تتوقف الشخصيات لحظة لالتقاط الأنفاس بينما يتصاعد التوتر استجابةً لـ($instruction).")
        }
        return scene.copy(
            actionDescription = updatedAction,
            dialogueBlock = updatedDialogue
        )
    }

    override suspend fun requestConceptVisual(
        imagePrompt: String,
        aspectRatio: String
    ): VisualGenerationOutcome {
        delay(250)
        return VisualGenerationOutcome.RequiresFirebase(
            "توليد اللوحات البصرية الحية بالذكاء الاصطناعي يتطلب تفعيل Firebase AI Logic. يمكنك إرفاق صورة مرجعية من جهازك مباشرة."
        )
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
