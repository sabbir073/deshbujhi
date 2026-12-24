package com.smartlab.deshbujhi.core.designsystem.scene

/** Which colour of the palette a part of a landmark takes. */
internal enum class LandmarkRole { Wall, SecondWall, Detail, Light, Cutout }

internal class LandmarkPart(val role: LandmarkRole, val path: String)

/**
 * The landmark of every level, as path data. The ground line is y = 0 and x = 0 is the middle;
 * a landmark is about 320 wide and 184 high. Generated from design/v2/scenes.json.
 */
internal val Landmarks: List<List<LandmarkPart>> = listOf(
    // Level 1: School with a flag
    listOf(
        LandmarkPart(LandmarkRole.Detail, "M-113.5 -118H-110.5V0H-113.5Z"),
        LandmarkPart(LandmarkRole.Light, "M-110.5 -116q10 -5 20 0t18 0v22q-9 5 -18 0t-20 0Z"),
        LandmarkPart(LandmarkRole.Wall, "M-84 -54H92V0H-84Z"),
        LandmarkPart(LandmarkRole.Detail, "M-96 -54L104 -54L88 -80L-80 -80Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-20 -92H28V-52H-20Z"),
        LandmarkPart(LandmarkRole.Detail, "M-28 -92L36 -92L4 -114Z"),
        LandmarkPart(LandmarkRole.Light, "M-4 -80A8 8 0 1 0 12 -80A8 8 0 1 0 -4 -80ZM-8 0V-28A12 12 0 0 1 16 -28V0ZM-72 -40H-56V-20H-72ZM-48 -40H-32V-20H-48ZM40 -40H56V-20H40ZM64 -40H80V-20H64Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-92 -6H100V0H-92Z"),
    ),
    // Level 2: Fire station and siren tower
    listOf(
        LandmarkPart(LandmarkRole.SecondWall, "M62 -150H100V0H62Z"),
        LandmarkPart(LandmarkRole.Detail, "M54 -158H108V-148H54ZM60 -120H102V-115H60Z"),
        LandmarkPart(LandmarkRole.Light, "M70 -158A11 11 0 0 1 92 -158ZM74 -142H88V-126H74Z"),
        LandmarkPart(LandmarkRole.Detail, "M77 -172H85V-168H77Z"),
        LandmarkPart(LandmarkRole.Wall, "M-108 -74H58V0H-108Z"),
        LandmarkPart(LandmarkRole.Detail, "M-116 -84H66V-72H-116Z"),
        LandmarkPart(LandmarkRole.Light, "M-96 -50H-38V0H-96ZM-22 -50H36V0H-22Z"),
        LandmarkPart(LandmarkRole.Detail, "M-96 -42H-38V-39H-96ZM-96 -31H-38V-28H-96ZM-96 -20H-38V-17H-96ZM-96 -9H-38V-6H-96ZM-22 -42H36V-39H-22ZM-22 -31H36V-28H-22ZM-22 -20H36V-17H-22ZM-22 -9H36V-6H-22Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-56 -70H-4A4 4 0 0 1 0 -66V-60A4 4 0 0 1 -4 -56H-56A4 4 0 0 1 -60 -60V-66A4 4 0 0 1 -56 -70Z"),
    ),
    // Level 3: Steel railway bridge over the river
    listOf(
        LandmarkPart(LandmarkRole.SecondWall, "M-150 -46L-132 -80L-68 -80L-50 -46L-55 -46L-71 -75L-129 -75L-145 -46ZM-50 -46L-32 -80L32 -80L50 -46L45 -46L29 -75L-29 -75L-45 -46ZM50 -46L68 -80L132 -80L150 -46L145 -46L129 -75L71 -75L55 -46ZM-133.4 -76.6L-101.4 -44.6L-98.6 -47.4L-130.6 -79.4ZM-69.4 -79.4L-101.4 -47.4L-98.6 -44.6L-66.6 -76.6ZM-114.5 -46L-114.5 -78L-117.5 -78L-117.5 -46ZM-82.5 -46L-82.5 -78L-85.5 -78L-85.5 -46ZM-33.4 -76.6L-1.4 -44.6L1.4 -47.4L-30.6 -79.4ZM30.6 -79.4L-1.4 -47.4L1.4 -44.6L33.4 -76.6ZM-14.5 -46L-14.5 -78L-17.5 -78L-17.5 -46ZM17.5 -46L17.5 -78L14.5 -78L14.5 -46ZM66.6 -76.6L98.6 -44.6L101.4 -47.4L69.4 -79.4ZM130.6 -79.4L98.6 -47.4L101.4 -44.6L133.4 -76.6ZM85.5 -46L85.5 -78L82.5 -78L82.5 -46ZM117.5 -46L117.5 -78L114.5 -78L114.5 -46Z"),
        LandmarkPart(LandmarkRole.Detail, "M-156 -48H156V-39H-156Z"),
        LandmarkPart(LandmarkRole.Wall, "M-159 -39L-141 -39L-137 4L-163 4ZM-59 -39L-41 -39L-37 4L-63 4ZM41 -39L59 -39L63 4L37 4ZM141 -39L159 -39L163 4L137 4Z"),
        LandmarkPart(LandmarkRole.Light, "M-101 -60H21A3 3 0 0 1 24 -57V-51A3 3 0 0 1 21 -48H-101A3 3 0 0 1 -104 -51V-57A3 3 0 0 1 -101 -60Z"),
        LandmarkPart(LandmarkRole.Detail, "M-98 -57H-90V-52H-98ZM-83 -57H-75V-52H-83ZM-68 -57H-60V-52H-68ZM-53 -57H-45V-52H-53ZM-38 -57H-30V-52H-38ZM-23 -57H-15V-52H-23ZM-8 -57H0V-52H-8ZM7 -57H15V-52H7Z"),
        LandmarkPart(LandmarkRole.Light, "M-118.5 6H-77.5A1.5 1.5 0 0 1 -76 7.5V7.5A1.5 1.5 0 0 1 -77.5 9H-118.5A1.5 1.5 0 0 1 -120 7.5V7.5A1.5 1.5 0 0 1 -118.5 6ZM-38.5 10H18.5A1.5 1.5 0 0 1 20 11.5V11.5A1.5 1.5 0 0 1 18.5 13H-38.5A1.5 1.5 0 0 1 -40 11.5V11.5A1.5 1.5 0 0 1 -38.5 10ZM51.5 6H84.5A1.5 1.5 0 0 1 86 7.5V7.5A1.5 1.5 0 0 1 84.5 9H51.5A1.5 1.5 0 0 1 50 7.5V7.5A1.5 1.5 0 0 1 51.5 6Z"),
    ),
    // Level 4: Shaheed Minar
    listOf(
        LandmarkPart(LandmarkRole.Wall, "M-26 0L-26 -104L-32 -140L32 -140L26 -104L26 0ZM-70 0L-70 -92L-38 -92L-38 0ZM70 0L70 -92L38 -92L38 0ZM-108 0L-108 -64L-82 -64L-82 0ZM108 0L108 -64L82 -64L82 0Z"),
        LandmarkPart(LandmarkRole.Cutout, "M-18 0L-18 -102L-22 -132L-6 -132L-5 -102L-5 0ZM18 0L18 -102L22 -132L6 -132L5 -102L5 0ZM-63 -85H-57V0H-63ZM-51 -85H-45V0H-51ZM57 -85H63V0H57ZM45 -85H51V0H45ZM-102 -57H-97V0H-102ZM-92 -57H-87V0H-92ZM97 -57H102V0H97ZM87 -57H92V0H87Z"),
        LandmarkPart(LandmarkRole.Detail, "M-124 -8H124V0H-124Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-134 -3H134V3H-134Z"),
    ),
    // Level 5: National Martyrs' Memorial
    listOf(
        LandmarkPart(LandmarkRole.Wall, "M-96 0L96 0L0 -48Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-82 0L82 0L0 -68Z"),
        LandmarkPart(LandmarkRole.Wall, "M-68 0L68 0L0 -88Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-54 0L54 0L0 -108Z"),
        LandmarkPart(LandmarkRole.Wall, "M-40 0L40 0L0 -128Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-26 0L26 0L0 -148Z"),
        LandmarkPart(LandmarkRole.Wall, "M-12 0L12 0L0 -168Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-120 -3H120V4H-120Z"),
    ),
    // Level 6: Union office
    listOf(
        LandmarkPart(LandmarkRole.Wall, "M-78 -66H78V0H-78Z"),
        LandmarkPart(LandmarkRole.Detail, "M-94 -66L94 -66L74 -98L-74 -98Z"),
        LandmarkPart(LandmarkRole.Light, "M-14 -44H14V0H-14ZM-60 -48H-34V-24H-60ZM34 -48H60V-24H34Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-30 -88H30A4 4 0 0 1 34 -84V-78A4 4 0 0 1 30 -74H-30A4 4 0 0 1 -34 -78V-84A4 4 0 0 1 -30 -88Z"),
        LandmarkPart(LandmarkRole.Detail, "M-28 -83H-18V-79H-28ZM-13 -83H-3V-79H-13ZM2 -83H12V-79H2ZM17 -83H27V-79H17Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-88 -6H88V0H-88Z"),
    ),
    // Level 7: The Constitution monument
    listOf(
        LandmarkPart(LandmarkRole.SecondWall, "M-104 -8H104V0H-104ZM-88 -18H88V-8H-88Z"),
        LandmarkPart(LandmarkRole.Wall, "M-76 -72H-62V-18H-76ZM-48.4 -72H-34.4V-18H-48.4ZM-20.8 -72H-6.8V-18H-20.8ZM6.8 -72H20.8V-18H6.8ZM34.4 -72H48.4V-18H34.4ZM62 -72H76V-18H62Z"),
        LandmarkPart(LandmarkRole.Detail, "M-84 -82H84V-70H-84Z"),
        LandmarkPart(LandmarkRole.Light, "M0 -82Q-34 -102 -74 -88V-140Q-34 -154 0 -132Q34 -154 74 -140V-88Q34 -102 0 -82Z"),
        LandmarkPart(LandmarkRole.Wall, "M-62 -128Q-34 -136 -10 -124v4Q-34 -132 -62 -124ZM62 -128Q34 -136 10 -124v4Q34 -132 62 -124ZM-62 -114Q-34 -122 -10 -110v4Q-34 -118 -62 -110ZM62 -114Q34 -122 10 -110v4Q34 -118 62 -110ZM-62 -100Q-34 -108 -10 -96v4Q-34 -104 -62 -96ZM62 -100Q34 -108 10 -96v4Q34 -104 62 -96ZM-2 -132H2V-82H-2Z"),
    ),
    // Level 8: Town hall with a clock
    listOf(
        LandmarkPart(LandmarkRole.Wall, "M-104 -60H104V0H-104Z"),
        LandmarkPart(LandmarkRole.Detail, "M-112 -70H112V-58H-112Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-24 -136H24V0H-24Z"),
        LandmarkPart(LandmarkRole.Detail, "M-32 -136L32 -136L0 -168Z"),
        LandmarkPart(LandmarkRole.Light, "M-15 -112A15 15 0 1 0 15 -112A15 15 0 1 0 -15 -112ZM-13 0V-31A13 13 0 0 1 13 -31V0ZM-94 -44H-81V-22H-94ZM-72 -44H-59V-22H-72ZM-50 -44H-37V-22H-50ZM37 -44H50V-22H37ZM59 -44H72V-22H59ZM81 -44H94V-22H81Z"),
        LandmarkPart(LandmarkRole.Detail, "M-1.5 -123H1.5V-111H-1.5ZM-1.5 -113H8.5V-110H-1.5Z"),
    ),
    // Level 9: Painted campus wall
    listOf(
        LandmarkPart(LandmarkRole.Wall, "M-128 -92H128V0H-128Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-136 -100H136V-88H-136ZM-136 -6H136V0H-136Z"),
        LandmarkPart(LandmarkRole.Detail, "M-128 -22H128V-6H-128Z"),
        LandmarkPart(LandmarkRole.Light, "M-100 -22A30 30 0 0 1 -40 -22ZM-106 -24.5L-120 -24.5L-120 -19.5L-106 -19.5ZM-99.9 -42.2L-112.1 -49.2L-114.6 -44.8L-102.4 -37.8ZM-85.8 -54.4L-92.8 -66.6L-97.2 -64.1L-90.2 -51.9ZM-67.5 -58L-67.5 -72L-72.5 -72L-72.5 -58ZM-49.8 -51.9L-42.8 -64.1L-47.2 -66.6L-54.2 -54.4ZM-37.6 -37.8L-25.4 -44.8L-27.9 -49.2L-40.1 -42.2ZM-34 -19.5L-20 -19.5L-20 -24.5L-34 -24.5ZM-14 -58q15 -24 28 0q13 -24 28 0q-15 -10 -28 6q-13 -16 -28 -6ZM34 -36q9 -15 18 0q9 -15 18 0q-9 -7 -18 4q-9 -11 -18 -4Z"),
        LandmarkPart(LandmarkRole.Cutout, "M-8.5 -45A6.5 6.5 0 1 0 4.5 -45A6.5 6.5 0 1 0 -8.5 -45ZM0.1 -38.8A6.5 6.5 0 1 0 13.1 -38.8A6.5 6.5 0 1 0 0.1 -38.8ZM-3.2 -28.7A6.5 6.5 0 1 0 9.8 -28.7A6.5 6.5 0 1 0 -3.2 -28.7ZM-13.8 -28.7A6.5 6.5 0 1 0 -0.8 -28.7A6.5 6.5 0 1 0 -13.8 -28.7ZM-17.1 -38.8A6.5 6.5 0 1 0 -4.1 -38.8A6.5 6.5 0 1 0 -17.1 -38.8ZM-3.5 -30H-0.5V-22H-3.5ZM-125.5 -88H-92.5A2.5 2.5 0 0 1 -90 -85.5V-85.5A2.5 2.5 0 0 1 -92.5 -83H-125.5A2.5 2.5 0 0 1 -128 -85.5V-85.5A2.5 2.5 0 0 1 -125.5 -88ZM-55.5 -88H-22.5A2.5 2.5 0 0 1 -20 -85.5V-85.5A2.5 2.5 0 0 1 -22.5 -83H-55.5A2.5 2.5 0 0 1 -58 -85.5V-85.5A2.5 2.5 0 0 1 -55.5 -88ZM14.5 -88H47.5A2.5 2.5 0 0 1 50 -85.5V-85.5A2.5 2.5 0 0 1 47.5 -83H14.5A2.5 2.5 0 0 1 12 -85.5V-85.5A2.5 2.5 0 0 1 14.5 -88ZM84.5 -88H117.5A2.5 2.5 0 0 1 120 -85.5V-85.5A2.5 2.5 0 0 1 117.5 -83H84.5A2.5 2.5 0 0 1 82 -85.5V-85.5A2.5 2.5 0 0 1 84.5 -88Z"),
        LandmarkPart(LandmarkRole.Light, "M-7 -36A5 5 0 1 0 3 -36A5 5 0 1 0 -7 -36Z"),
        LandmarkPart(LandmarkRole.Detail, "M78.5 0.3L94.5 -117.7L89.5 -118.3L73.5 -0.3ZM106.5 0.1L110.5 -117.9L105.5 -118.1L101.5 -0.1ZM79 -14L103 -14L103 -18L79 -18ZM81.4 -32L103.8 -32L103.8 -36L81.4 -36ZM83.8 -50L104.6 -50L104.6 -54L83.8 -54ZM86.2 -68L105.4 -68L105.4 -72L86.2 -72ZM88.6 -86L106.2 -86L106.2 -90L88.6 -90ZM91 -104L107 -104L107 -108L91 -108ZM44 0L46 -18L66 -18L64 0Z"),
        LandmarkPart(LandmarkRole.Cutout, "M46 -21H66A2 2 0 0 1 68 -19V-18A2 2 0 0 1 66 -16H46A2 2 0 0 1 44 -18V-19A2 2 0 0 1 46 -21Z"),
    ),
    // Level 10: Fort gate
    listOf(
        LandmarkPart(LandmarkRole.Wall, "M-70 -92H70V0H-70ZM-104 -70H-70V0H-104ZM70 -70H104V0H70Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-78 -104H78V-92H-78ZM-108 -76H-66V-68H-108ZM66 -76H108V-68H66Z"),
        LandmarkPart(LandmarkRole.Light, "M-23 0V-42Q-23 -60.2 0 -70Q23 -60.2 23 -42V0ZM-57 -44V-62Q-57 -69.8 -48 -74Q-39 -69.8 -39 -62V-44ZM39 -44V-62Q39 -69.8 48 -74Q57 -69.8 57 -62V-44ZM-95 -18V-37.2Q-95 -45.5 -87 -50Q-79 -45.5 -79 -37.2V-18ZM79 -18V-37.2Q79 -45.5 87 -50Q95 -45.5 95 -37.2V-18Z"),
        LandmarkPart(LandmarkRole.Detail, "M-15 0V-31.2Q-15 -44.7 0 -52Q15 -44.7 15 -31.2V0ZM-57 -10V-25.6Q-57 -32.4 -48 -36Q-39 -32.4 -39 -25.6V-10ZM39 -10V-25.6Q39 -32.4 48 -36Q57 -32.4 57 -25.6V-10Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-70 -122H-50V-104H-70ZM50 -122H70V-104H50ZM-24 -124H24V-104H-24Z"),
        LandmarkPart(LandmarkRole.Detail, "M-73 -122C-76.1 -135.6 -65.2 -139.6 -60 -144C-54.8 -139.6 -43.9 -135.6 -47 -122ZM47 -122C43.9 -135.6 54.8 -139.6 60 -144C65.2 -139.6 76.1 -135.6 73 -122ZM-23 -124C-28.5 -145.1 -9.2 -151.2 0 -158C9.2 -151.2 28.5 -145.1 23 -124ZM-105 -76C-109.3 -90.9 -94.2 -95.2 -87 -100C-79.8 -95.2 -64.7 -90.9 -69 -76ZM69 -76C64.7 -90.9 79.8 -95.2 87 -100C94.2 -95.2 109.3 -90.9 105 -76Z"),
    ),
    // Level 11: Paharpur monastery
    listOf(
        LandmarkPart(LandmarkRole.SecondWall, "M-130 0L-112 -24L112 -24L130 0Z"),
        LandmarkPart(LandmarkRole.Wall, "M-98 -24L-86 -54L86 -54L98 -24Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-66 -54L-58 -84L58 -84L66 -54Z"),
        LandmarkPart(LandmarkRole.Wall, "M-36 -84L-28 -126L28 -126L36 -84Z"),
        LandmarkPart(LandmarkRole.Detail, "M-16 0L-7 -84L7 -84L16 0ZM-34 -130H34V-125H-34Z"),
        LandmarkPart(LandmarkRole.Light, "M-82 -42H-74V-34H-82ZM-66 -42H-58V-34H-66ZM-50 -42H-42V-34H-50ZM-34 -42H-26V-34H-34ZM26 -42H34V-34H26ZM42 -42H50V-34H42ZM58 -42H66V-34H58ZM74 -42H82V-34H74ZM-50 -73H-43V-65H-50ZM-36 -73H-29V-65H-36ZM-22 -73H-15V-65H-22ZM15 -73H22V-65H15ZM29 -73H36V-65H29ZM43 -73H50V-65H43ZM-8 -88V-104A8 8 0 0 1 8 -104V-88Z"),
    ),
    // Level 12: Ahsan Manzil
    listOf(
        LandmarkPart(LandmarkRole.Wall, "M-122 -64H122V0H-122Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-40 -86H40V0H-40ZM-128 -70H128V-63H-128Z"),
        LandmarkPart(LandmarkRole.Detail, "M-46 -92H46V-84H-46Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-24 -108H24V-92H-24Z"),
        LandmarkPart(LandmarkRole.Detail, "M-27 -108C-33.5 -137.8 -10.8 -146.4 0 -156C10.8 -146.4 33.5 -137.8 27 -108ZM-1.5 -166H1.5V-154H-1.5Z"),
        LandmarkPart(LandmarkRole.Light, "M-115.5 -38V-52.5A7.5 7.5 0 0 1 -100.5 -52.5V-38ZM-115.5 -6V-22.5A7.5 7.5 0 0 1 -100.5 -22.5V-6ZM44.5 -38V-52.5A7.5 7.5 0 0 1 59.5 -52.5V-38ZM44.5 -6V-22.5A7.5 7.5 0 0 1 59.5 -22.5V-6ZM-87.5 -38V-52.5A7.5 7.5 0 0 1 -72.5 -52.5V-38ZM-87.5 -6V-22.5A7.5 7.5 0 0 1 -72.5 -22.5V-6ZM72.5 -38V-52.5A7.5 7.5 0 0 1 87.5 -52.5V-38ZM72.5 -6V-22.5A7.5 7.5 0 0 1 87.5 -22.5V-6ZM-59.5 -38V-52.5A7.5 7.5 0 0 1 -44.5 -52.5V-38ZM-59.5 -6V-22.5A7.5 7.5 0 0 1 -44.5 -22.5V-6ZM100.5 -38V-52.5A7.5 7.5 0 0 1 115.5 -52.5V-38ZM100.5 -6V-22.5A7.5 7.5 0 0 1 115.5 -22.5V-6ZM-9 -46V-67A9 9 0 0 1 9 -67V-46ZM-32 -46V-64A6 6 0 0 1 -20 -64V-46ZM20 -46V-64A6 6 0 0 1 32 -64V-46Z"),
        LandmarkPart(LandmarkRole.Detail, "M-52 0L-16 -42L16 -42L52 0Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-42 -8H42V-5H-42ZM-34 -17H34V-14H-34ZM-26 -26H26V-23H-26ZM-18 -35H18V-32H-18Z"),
    ),
    // Level 13: Curzon Hall
    listOf(
        LandmarkPart(LandmarkRole.Wall, "M-124 -56H124V0H-124ZM-36 -92H36V0H-36Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-130 -62H130V-55H-130ZM-42 -98H42V-91H-42Z"),
        LandmarkPart(LandmarkRole.Light, "M-17 0V-37.2Q-17 -53.3 0 -62Q17 -53.3 17 -37.2V0ZM-118.5 -8V-28.4Q-118.5 -37.2 -112 -42Q-105.5 -37.2 -105.5 -28.4V-8ZM-97.5 -8V-28.4Q-97.5 -37.2 -91 -42Q-84.5 -37.2 -84.5 -28.4V-8ZM-76.5 -8V-28.4Q-76.5 -37.2 -70 -42Q-63.5 -37.2 -63.5 -28.4V-8ZM-55.5 -8V-28.4Q-55.5 -37.2 -49 -42Q-42.5 -37.2 -42.5 -28.4V-8ZM42.5 -8V-28.4Q42.5 -37.2 49 -42Q55.5 -37.2 55.5 -28.4V-8ZM63.5 -8V-28.4Q63.5 -37.2 70 -42Q76.5 -37.2 76.5 -28.4V-8ZM84.5 -8V-28.4Q84.5 -37.2 91 -42Q97.5 -37.2 97.5 -28.4V-8ZM105.5 -8V-28.4Q105.5 -37.2 112 -42Q118.5 -37.2 118.5 -28.4V-8Z"),
        LandmarkPart(LandmarkRole.Detail, "M-10 0V-25.2Q-10 -36.1 0 -42Q10 -36.1 10 -25.2V0Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-34 -114H-22V-98H-34ZM22 -114H34V-98H22ZM-122 -78H-108V-62H-122ZM108 -78H122V-62H108Z"),
        LandmarkPart(LandmarkRole.Detail, "M-39 -114C-41.6 -126.4 -32.4 -130 -28 -134C-23.6 -130 -14.4 -126.4 -17 -114ZM17 -114C14.4 -126.4 23.6 -130 28 -134C32.4 -130 41.6 -126.4 39 -114ZM-127 -78C-129.9 -90.4 -119.8 -94 -115 -98C-110.2 -94 -100.1 -90.4 -103 -78ZM103 -78C100.1 -90.4 110.2 -94 115 -98C119.8 -94 129.9 -90.4 127 -78ZM-14 -98C-17.4 -112.9 -5.6 -117.2 0 -122C5.6 -117.2 17.4 -112.9 14 -98Z"),
    ),
    // Level 14: Airport and control tower
    listOf(
        LandmarkPart(LandmarkRole.SecondWall, "M64 0L70 -108L90 -108L96 0Z"),
        LandmarkPart(LandmarkRole.Detail, "M50 -136L110 -136L100 -108L60 -108ZM56 -144H104V-136H56ZM78 -160H82V-144H78Z"),
        LandmarkPart(LandmarkRole.Light, "M57 -131L103 -131L98 -116L62 -116Z"),
        LandmarkPart(LandmarkRole.Wall, "M-126 0V-40Q-50 -78 60 -44V0Z"),
        LandmarkPart(LandmarkRole.Detail, "M-134 -36Q-50 -84 66 -44L64 -36Q-50 -74 -132 -28Z"),
        LandmarkPart(LandmarkRole.Light, "M-114 -30H-100V-12H-114ZM-94 -30H-80V-12H-94ZM-74 -30H-60V-12H-74ZM-54 -30H-40V-12H-54ZM-34 -30H-20V-12H-34ZM-14 -30H0V-12H-14ZM6 -30H20V-12H6ZM26 -30H40V-12H26Z"),
        LandmarkPart(LandmarkRole.Detail, "M-120 -112l58 -16q12 -3 14 3q1 5 -9 8l-14 4l-22 28l-8 2l10 -25l-20 5l-8 10l-6 1l3 -18Z"),
    ),
    // Level 15: Neighbourhood market
    listOf(
        LandmarkPart(LandmarkRole.Wall, "M-120 -58H-48V0H-120ZM-42 -78H42V0H-42ZM48 -58H120V0H48Z"),
        LandmarkPart(LandmarkRole.Light, "M-108 -34H-60V-10H-108ZM-28 -44H28V-14H-28ZM60 -34H108V-10H60Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-124 -58L-104 -58L-104 -40L-124 -40ZM-84 -58L-64 -58L-64 -40L-84 -40ZM-48 -74H-28.8V-52H-48ZM-9.6 -74H9.6V-52H-9.6ZM28.8 -74H48V-52H28.8ZM44 -58H64V-40H44ZM84 -58H104V-40H84Z"),
        LandmarkPart(LandmarkRole.Detail, "M-104 -58H-84V-40H-104ZM-64 -58H-44V-40H-64ZM-28.8 -74H-9.6V-52H-28.8ZM9.6 -74H28.8V-52H9.6ZM64 -58H84V-40H64ZM104 -58H124V-40H104ZM-128 -64H-40V-57H-128ZM-52 -82H52V-73H-52ZM40 -64H128V-57H40Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-26 -104H26A4 4 0 0 1 30 -100V-90A4 4 0 0 1 26 -86H-26A4 4 0 0 1 -30 -90V-100A4 4 0 0 1 -26 -104Z"),
        LandmarkPart(LandmarkRole.Detail, "M-22 -97H22V-93H-22ZM-3 -86H3V-81H-3ZM-108 -12H-60V0H-108ZM-28 -16H28V0H-28ZM60 -12H108V0H60Z"),
    ),
    // Level 16: National Parliament
    listOf(
        LandmarkPart(LandmarkRole.Wall, "M-144 -10H144V0H-144ZM-48 -102H48V-8H-48ZM-94 -80H-52V-8H-94ZM52 -80H94V-8H52ZM-132 -60H-98V-8H-132ZM98 -60H132V-8H98Z"),
        LandmarkPart(LandmarkRole.Cutout, "M-37 -64A15 15 0 1 0 -7 -64A15 15 0 1 0 -37 -64ZM7 -64A15 15 0 1 0 37 -64A15 15 0 1 0 7 -64ZM-5 -42H5V-12H-5ZM-88 -22L-58 -22L-73 -62ZM58 -22L88 -22L73 -62ZM-125 -36A10 10 0 1 0 -105 -36A10 10 0 1 0 -125 -36ZM105 -36A10 10 0 1 0 125 -36A10 10 0 1 0 105 -36Z"),
    ),
    // Level 17: The Secretariat
    listOf(
        LandmarkPart(LandmarkRole.SecondWall, "M-122 -86H-44V0H-122ZM50 -70H124V0H50Z"),
        LandmarkPart(LandmarkRole.Wall, "M-52 -146H52V0H-52Z"),
        LandmarkPart(LandmarkRole.Detail, "M-58 -154H58V-145H-58ZM-128 -92H-48V-85H-128ZM46 -76H128V-69H46ZM-20 -168H20V-154H-20Z"),
        LandmarkPart(LandmarkRole.Light, "M-24 -136H-13V-126H-24ZM-6 -136H5V-126H-6ZM12 -136H23V-126H12ZM30 -136H41V-126H30ZM-42 -118H-31V-108H-42ZM-24 -118H-13V-108H-24ZM-6 -118H5V-108H-6ZM12 -118H23V-108H12ZM-42 -100H-31V-90H-42ZM-6 -100H5V-90H-6ZM12 -100H23V-90H12ZM30 -100H41V-90H30ZM-42 -82H-31V-72H-42ZM-24 -82H-13V-72H-24ZM-6 -82H5V-72H-6ZM12 -82H23V-72H12ZM30 -82H41V-72H30ZM-42 -64H-31V-54H-42ZM-24 -64H-13V-54H-24ZM12 -64H23V-54H12ZM30 -64H41V-54H30ZM-42 -46H-31V-36H-42ZM-24 -46H-13V-36H-24ZM-6 -46H5V-36H-6ZM12 -46H23V-36H12ZM30 -46H41V-36H30ZM-93 -76H-81V-67H-93ZM-74 -76H-62V-67H-74ZM-112 -59H-100V-50H-112ZM-93 -59H-81V-50H-93ZM-74 -59H-62V-50H-74ZM-112 -42H-100V-33H-112ZM-93 -42H-81V-33H-93ZM-112 -25H-100V-16H-112ZM-74 -25H-62V-16H-74ZM66 -60H77V-51H66ZM84 -60H95V-51H84ZM66 -43H77V-34H66ZM102 -43H113V-34H102ZM84 -26H95V-17H84ZM102 -26H113V-17H102ZM-13 -20H13V0H-13Z"),
    ),
    // Level 18: Banyan tree and ektara
    listOf(
        LandmarkPart(LandmarkRole.Detail, "M-46 0Q-34 -34 -44 -62L-30 -66Q-24 -44 -18 -66L-6 -62Q-18 -34 -4 0ZM-96 -62H-93V0H-96ZM-83 -62H-80V-12H-83ZM-70 -62H-67V-8H-70ZM-57 -62H-54V-4H-57ZM-44 -62H-41V0H-44ZM8 -60H11V-2H8ZM21 -60H24V-11H21ZM34 -60H37V-20H34Z"),
        LandmarkPart(LandmarkRole.Wall, "M-114 -80A32 32 0 1 0 -50 -80A32 32 0 1 0 -114 -80ZM-86 -104A40 40 0 1 0 -6 -104A40 40 0 1 0 -86 -104ZM-38 -98A36 36 0 1 0 34 -98A36 36 0 1 0 -38 -98ZM0 -74A26 26 0 1 0 52 -74A26 26 0 1 0 0 -74ZM-64 -74A34 34 0 1 0 4 -74A34 34 0 1 0 -64 -74ZM-120 -66A18 18 0 1 0 -84 -66A18 18 0 1 0 -120 -66Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-82 -112A22 22 0 1 0 -38 -112A22 22 0 1 0 -82 -112ZM-32 -106A18 18 0 1 0 4 -106A18 18 0 1 0 -32 -106Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-116 -6H56V0H-116Z"),
        LandmarkPart(LandmarkRole.Light, "M72 0Q54 -2 54 -20Q54 -40 82 -40Q110 -40 110 -20Q110 -2 92 0Z"),
        LandmarkPart(LandmarkRole.Detail, "M64.5 -35.5L81.5 -127.5L76.5 -128.5L59.5 -36.5ZM104.5 -36.5L87.5 -128.5L82.5 -127.5L99.5 -35.5ZM79 -138H85A4 4 0 0 1 89 -134V-128A4 4 0 0 1 85 -124H79A4 4 0 0 1 75 -128V-134A4 4 0 0 1 79 -138ZM81 -128H83V-32H81ZM74 -20A8 8 0 1 0 90 -20A8 8 0 1 0 74 -20Z"),
    ),
    // Level 19: Supreme Court
    listOf(
        LandmarkPart(LandmarkRole.Wall, "M-126 -54H126V0H-126ZM-46 -68H46V0H-46Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-132 -60H132V-53H-132ZM-52 -76H52V-67H-52ZM-32 -94H32V-76H-32Z"),
        LandmarkPart(LandmarkRole.Light, "M-119.5 -8V-36.5A5.5 5.5 0 0 1 -108.5 -36.5V-8ZM-99.5 -8V-36.5A5.5 5.5 0 0 1 -88.5 -36.5V-8ZM-79.5 -8V-36.5A5.5 5.5 0 0 1 -68.5 -36.5V-8ZM-59.5 -8V-36.5A5.5 5.5 0 0 1 -48.5 -36.5V-8ZM48.5 -8V-36.5A5.5 5.5 0 0 1 59.5 -36.5V-8ZM68.5 -8V-36.5A5.5 5.5 0 0 1 79.5 -36.5V-8ZM88.5 -8V-36.5A5.5 5.5 0 0 1 99.5 -36.5V-8ZM108.5 -8V-36.5A5.5 5.5 0 0 1 119.5 -36.5V-8ZM-34 -56H-23V0H-34ZM-15 -56H-4V0H-15ZM4 -56H15V0H4ZM23 -56H34V0H23Z"),
        LandmarkPart(LandmarkRole.Detail, "M-34 -94A34 34 0 0 1 34 -94ZM-5 -138H5V-128H-5ZM-1.5 -152H1.5V-136H-1.5Z"),
        LandmarkPart(LandmarkRole.SecondWall, "M-121 -60A13 13 0 0 1 -95 -60ZM95 -60A13 13 0 0 1 121 -60ZM-54 -5H54V0H-54Z"),
    ),
    // Level 20: Summit
    listOf(
        LandmarkPart(LandmarkRole.SecondWall, "M-150 0L-78 -96L-40 -52L-6 0ZM10 0L76 -104L150 0Z"),
        LandmarkPart(LandmarkRole.Wall, "M-104 0L2 -150L112 0Z"),
        LandmarkPart(LandmarkRole.Detail, "M-104 0L2 -150L-16 -88L-2 -60L-34 0Z"),
        LandmarkPart(LandmarkRole.Light, "M20 0Q58 -18 30 -36Q2 -52 26 -72Q42 -86 18 -100Q6 -110 4 -126L0 -126Q0 -108 11 -98Q26 -86 12 -74Q-16 -52 12 -34Q34 -18 -6 0Z"),
        LandmarkPart(LandmarkRole.Detail, "M0.5 -186H3.5V-146H0.5Z"),
        LandmarkPart(LandmarkRole.Light, "M3.5 -184q8 -5 16 0t14.4 0v17.6q-7.2 5 -14.4 0t-16 0Z"),
    ),
)
