package com.example.util

data class MapZonePolygon(
    val code: String,
    val name: String,
    val isCoastal: Boolean,
    val labelX: Float,
    val labelY: Float,
    val polygons: List<List<Pair<Float, Float>>>
)

object AemetCanaryMapData {
    const val MAP_WIDTH = 1000f
    const val MAP_HEIGHT = 440f

    val ZONES: List<MapZonePolygon> by lazy {
        listOf(
            MapZonePolygon(
                code = "659001",
                name = "Norte de Gran Canaria",
                isCoastal = false,
                labelX = 539.7f,
                labelY = 289.8f,
                polygons = listOf(listOf(Pair(503.0f, 297.6f), Pair(510.3f, 291.3f), Pair(509.7f, 288.6f), Pair(513.5f, 279.8f), Pair(511.6f, 276.9f), Pair(516.2f, 276.5f), Pair(518.6f, 279.1f), Pair(523.7f, 277.0f), Pair(527.5f, 282.0f), Pair(530.2f, 282.9f), Pair(538.9f, 283.5f), Pair(542.5f, 282.1f), Pair(551.8f, 288.6f), Pair(558.5f, 285.4f), Pair(556.9f, 282.3f), Pair(559.4f, 280.0f), Pair(561.1f, 279.1f), Pair(563.7f, 280.9f), Pair(562.4f, 287.2f), Pair(562.7f, 283.3f), Pair(560.4f, 288.9f), Pair(560.8f, 285.6f), Pair(559.1f, 285.4f), Pair(558.6f, 287.2f), Pair(560.9f, 293.6f), Pair(558.7f, 301.3f), Pair(562.3f, 307.1f), Pair(561.1f, 307.5f), Pair(557.6f, 305.3f), Pair(541.8f, 309.8f), Pair(538.3f, 303.8f), Pair(527.0f, 307.5f), Pair(514.2f, 298.1f), Pair(503.5f, 301.8f), Pair(503.0f, 297.6f)))
            ),
            MapZonePolygon(
                code = "659003",
                name = "Cumbres de Gran Canaria",
                isCoastal = false,
                labelX = 518.3f,
                labelY = 313.8f,
                polygons = listOf(listOf(Pair(502.8f, 318.7f), Pair(501.1f, 309.2f), Pair(505.0f, 311.1f), Pair(508.3f, 309.0f), Pair(510.9f, 310.3f), Pair(514.9f, 307.6f), Pair(519.2f, 308.5f), Pair(524.9f, 305.9f), Pair(527.0f, 307.5f), Pair(538.3f, 303.8f), Pair(541.8f, 309.8f), Pair(535.3f, 312.6f), Pair(533.7f, 318.9f), Pair(530.9f, 317.2f), Pair(527.8f, 318.6f), Pair(525.7f, 315.9f), Pair(514.4f, 325.0f), Pair(510.5f, 322.7f), Pair(511.6f, 319.0f), Pair(510.4f, 317.6f), Pair(504.5f, 317.0f), Pair(502.8f, 318.7f)))
            ),
            MapZonePolygon(
                code = "659004",
                name = "Este, sur y oeste de Gran Canaria",
                isCoastal = false,
                labelX = 523.4f,
                labelY = 323.5f,
                polygons = listOf(listOf(Pair(490.1f, 332.4f), Pair(485.3f, 322.4f), Pair(486.3f, 311.0f), Pair(489.9f, 304.9f), Pair(489.2f, 303.2f), Pair(496.6f, 301.9f), Pair(499.6f, 298.2f), Pair(503.0f, 297.6f), Pair(502.8f, 301.3f), Pair(506.3f, 301.8f), Pair(514.2f, 298.1f), Pair(524.6f, 305.4f), Pair(520.4f, 308.3f), Pair(514.9f, 307.6f), Pair(510.9f, 310.3f), Pair(508.3f, 309.0f), Pair(505.0f, 311.1f), Pair(500.8f, 309.3f), Pair(502.8f, 318.7f), Pair(504.5f, 317.0f), Pair(510.4f, 317.6f), Pair(511.6f, 319.0f), Pair(510.5f, 322.7f), Pair(514.4f, 325.0f), Pair(525.7f, 315.9f), Pair(527.8f, 318.6f), Pair(530.9f, 317.2f), Pair(533.7f, 318.9f), Pair(535.3f, 312.6f), Pair(547.0f, 307.4f), Pair(557.6f, 305.3f), Pair(563.6f, 307.9f), Pair(565.7f, 311.8f), Pair(566.3f, 315.1f), Pair(563.2f, 318.4f), Pair(563.2f, 322.5f), Pair(566.7f, 326.1f), Pair(562.5f, 326.5f), Pair(559.8f, 333.5f), Pair(561.7f, 336.5f), Pair(560.6f, 339.8f), Pair(555.7f, 341.2f), Pair(552.2f, 348.8f), Pair(541.6f, 350.1f), Pair(530.5f, 353.9f), Pair(527.9f, 355.3f), Pair(526.7f, 358.9f), Pair(521.5f, 358.9f), Pair(518.2f, 355.9f), Pair(511.8f, 353.8f), Pair(509.1f, 355.0f), Pair(506.9f, 350.6f), Pair(505.2f, 350.6f), Pair(493.6f, 339.6f), Pair(490.1f, 332.4f)))
            ),
            MapZonePolygon(
                code = "659101",
                name = "Lanzarote",
                isCoastal = false,
                labelX = 885.6f,
                labelY = 135.3f,
                polygons = listOf(listOf(Pair(835.4f, 179.1f), Pair(834.3f, 173.1f), Pair(838.2f, 171.7f), Pair(843.8f, 166.1f), Pair(845.3f, 151.2f), Pair(852.2f, 143.8f), Pair(858.8f, 139.6f), Pair(864.6f, 138.6f), Pair(866.9f, 140.0f), Pair(876.0f, 134.7f), Pair(876.0f, 132.5f), Pair(880.0f, 134.3f), Pair(885.7f, 131.0f), Pair(894.2f, 135.1f), Pair(898.7f, 131.2f), Pair(899.7f, 126.1f), Pair(904.8f, 117.3f), Pair(909.6f, 114.0f), Pair(910.1f, 116.3f), Pair(916.8f, 120.2f), Pair(915.1f, 130.1f), Pair(908.7f, 134.3f), Pair(910.8f, 141.5f), Pair(907.0f, 147.9f), Pair(906.6f, 154.8f), Pair(902.5f, 159.3f), Pair(895.9f, 161.8f), Pair(895.1f, 164.0f), Pair(894.7f, 162.2f), Pair(891.9f, 165.8f), Pair(889.8f, 164.7f), Pair(883.2f, 165.8f), Pair(875.0f, 170.6f), Pair(869.5f, 169.7f), Pair(859.5f, 171.4f), Pair(856.4f, 177.2f), Pair(849.6f, 183.3f), Pair(847.2f, 179.3f), Pair(838.5f, 178.0f), Pair(835.4f, 179.1f)), listOf(Pair(898.2f, 117.1f), Pair(896.3f, 114.9f), Pair(900.2f, 112.4f), Pair(904.1f, 103.8f), Pair(909.6f, 109.2f), Pair(903.5f, 116.1f), Pair(898.2f, 117.1f)), listOf(Pair(903.3f, 86.6f), Pair(901.9f, 83.8f), Pair(903.8f, 81.2f), Pair(906.8f, 80.6f), Pair(909.6f, 83.2f), Pair(906.0f, 86.4f), Pair(903.3f, 86.6f)), listOf(Pair(899.0f, 103.7f), Pair(898.9f, 101.2f), Pair(900.5f, 100.7f), Pair(899.0f, 103.7f)))
            ),
            MapZonePolygon(
                code = "659201",
                name = "Fuerteventura",
                isCoastal = false,
                labelX = 796.3f,
                labelY = 253.0f,
                polygons = listOf(listOf(Pair(842.2f, 201.9f), Pair(839.7f, 198.8f), Pair(843.6f, 196.5f), Pair(842.2f, 201.9f)), listOf(Pair(713.8f, 315.6f), Pair(716.7f, 312.4f), Pair(715.8f, 309.1f), Pair(717.3f, 307.4f), Pair(718.8f, 309.5f), Pair(724.0f, 310.0f), Pair(739.9f, 307.2f), Pair(749.1f, 303.3f), Pair(764.7f, 292.3f), Pair(770.8f, 270.7f), Pair(774.8f, 268.7f), Pair(777.8f, 264.6f), Pair(781.7f, 252.0f), Pair(790.1f, 245.9f), Pair(797.4f, 232.1f), Pair(803.6f, 225.0f), Pair(803.1f, 220.9f), Pair(809.1f, 210.4f), Pair(808.6f, 202.8f), Pair(810.3f, 203.7f), Pair(811.7f, 201.4f), Pair(821.8f, 198.2f), Pair(822.3f, 199.6f), Pair(824.6f, 197.3f), Pair(826.2f, 198.8f), Pair(831.2f, 197.0f), Pair(833.3f, 200.0f), Pair(834.8f, 199.6f), Pair(834.7f, 202.1f), Pair(838.1f, 203.4f), Pair(839.5f, 209.5f), Pair(838.0f, 235.5f), Pair(835.7f, 237.5f), Pair(834.1f, 244.5f), Pair(831.3f, 245.4f), Pair(829.6f, 248.4f), Pair(831.2f, 263.5f), Pair(823.8f, 276.9f), Pair(822.2f, 277.0f), Pair(821.0f, 284.6f), Pair(817.2f, 290.0f), Pair(811.9f, 293.9f), Pair(804.9f, 293.4f), Pair(800.2f, 296.9f), Pair(789.6f, 297.1f), Pair(764.4f, 301.6f), Pair(743.2f, 322.3f), Pair(719.1f, 313.8f), Pair(713.8f, 315.6f)))
            ),
            MapZonePolygon(
                code = "659302",
                name = "Cumbres de La Palma",
                isCoastal = false,
                labelX = 155.2f,
                labelY = 144.1f,
                polygons = listOf(listOf(Pair(152.1f, 162.8f), Pair(152.0f, 148.9f), Pair(149.3f, 143.5f), Pair(152.1f, 143.0f), Pair(148.8f, 139.9f), Pair(145.9f, 139.7f), Pair(152.3f, 127.5f), Pair(157.0f, 124.0f), Pair(163.3f, 128.7f), Pair(160.6f, 135.5f), Pair(162.9f, 140.0f), Pair(162.7f, 147.7f), Pair(159.0f, 154.2f), Pair(158.2f, 163.4f), Pair(152.1f, 162.8f)))
            ),
            MapZonePolygon(
                code = "659303",
                name = "Este de La Palma",
                isCoastal = false,
                labelX = 166.3f,
                labelY = 141.5f,
                polygons = listOf(listOf(Pair(158.7f, 162.5f), Pair(159.0f, 154.2f), Pair(162.0f, 149.7f), Pair(163.0f, 143.0f), Pair(160.6f, 135.5f), Pair(163.3f, 128.7f), Pair(159.0f, 124.6f), Pair(160.0f, 119.9f), Pair(163.5f, 111.0f), Pair(173.8f, 110.5f), Pair(175.6f, 111.5f), Pair(178.3f, 124.0f), Pair(182.3f, 130.9f), Pair(172.8f, 142.4f), Pair(175.0f, 152.1f), Pair(171.9f, 162.5f), Pair(166.6f, 167.1f), Pair(164.5f, 171.3f), Pair(157.5f, 166.9f), Pair(158.7f, 162.5f)))
            ),
            MapZonePolygon(
                code = "659304",
                name = "Oeste de La Palma",
                isCoastal = false,
                labelX = 150.1f,
                labelY = 140.1f,
                polygons = listOf(listOf(Pair(136.6f, 125.7f), Pair(134.5f, 122.1f), Pair(135.4f, 117.2f), Pair(146.9f, 107.5f), Pair(152.8f, 105.4f), Pair(156.4f, 109.1f), Pair(163.5f, 111.0f), Pair(160.0f, 119.9f), Pair(160.4f, 123.2f), Pair(153.2f, 126.4f), Pair(145.9f, 139.7f), Pair(148.8f, 139.9f), Pair(152.1f, 143.0f), Pair(149.3f, 143.5f), Pair(152.0f, 148.9f), Pair(152.1f, 162.8f), Pair(159.2f, 162.4f), Pair(157.5f, 166.9f), Pair(164.5f, 171.3f), Pair(155.1f, 182.6f), Pair(151.1f, 178.2f), Pair(150.8f, 165.4f), Pair(144.4f, 154.0f), Pair(144.9f, 150.3f), Pair(139.7f, 139.9f), Pair(136.6f, 125.7f)))
            ),
            MapZonePolygon(
                code = "659401",
                name = "La Gomera",
                isCoastal = false,
                labelX = 251.5f,
                labelY = 256.8f,
                polygons = listOf(listOf(Pair(233.3f, 248.4f), Pair(238.6f, 239.6f), Pair(248.7f, 238.2f), Pair(251.1f, 241.7f), Pair(259.3f, 242.9f), Pair(260.9f, 246.6f), Pair(263.8f, 247.1f), Pair(265.4f, 250.0f), Pair(271.3f, 253.2f), Pair(273.5f, 258.0f), Pair(273.4f, 264.5f), Pair(260.2f, 274.1f), Pair(257.9f, 273.6f), Pair(254.6f, 275.6f), Pair(242.3f, 273.8f), Pair(242.2f, 271.8f), Pair(234.9f, 266.7f), Pair(235.1f, 263.5f), Pair(230.8f, 258.6f), Pair(233.3f, 248.4f)))
            ),
            MapZonePolygon(
                code = "659501",
                name = "El Hierro",
                isCoastal = false,
                labelX = 109.0f,
                labelY = 309.3f,
                polygons = listOf(listOf(Pair(100.5f, 320.0f), Pair(83.2f, 314.5f), Pair(85.5f, 305.4f), Pair(89.7f, 303.9f), Pair(92.3f, 306.6f), Pair(98.7f, 308.5f), Pair(105.2f, 307.5f), Pair(114.3f, 301.4f), Pair(114.1f, 297.2f), Pair(124.7f, 293.5f), Pair(130.1f, 295.4f), Pair(132.2f, 303.2f), Pair(126.3f, 308.5f), Pair(123.2f, 315.4f), Pair(117.8f, 317.0f), Pair(112.3f, 331.6f), Pair(106.9f, 329.1f), Pair(104.4f, 323.2f), Pair(100.5f, 320.0f)), listOf(Pair(113.5f, 296.8f), Pair(113.5f, 296.8f)))
            ),
            MapZonePolygon(
                code = "659601",
                name = "Norte de Tenerife",
                isCoastal = false,
                labelX = 348.4f,
                labelY = 225.1f,
                polygons = listOf(listOf(Pair(316.1f, 217.3f), Pair(325.5f, 214.0f), Pair(329.1f, 217.4f), Pair(338.9f, 219.6f), Pair(342.3f, 217.9f), Pair(343.2f, 219.1f), Pair(344.7f, 217.1f), Pair(347.6f, 218.2f), Pair(349.2f, 216.1f), Pair(351.4f, 217.3f), Pair(352.7f, 215.3f), Pair(364.6f, 218.1f), Pair(374.0f, 214.4f), Pair(380.8f, 215.0f), Pair(395.9f, 204.0f), Pair(400.4f, 215.3f), Pair(395.0f, 221.1f), Pair(389.0f, 223.1f), Pair(380.4f, 235.8f), Pair(371.8f, 240.0f), Pair(369.6f, 246.1f), Pair(362.4f, 250.6f), Pair(353.0f, 253.7f), Pair(347.3f, 250.4f), Pair(347.0f, 242.7f), Pair(349.0f, 240.1f), Pair(330.0f, 229.6f), Pair(325.2f, 229.4f), Pair(325.1f, 232.9f), Pair(318.4f, 235.6f), Pair(313.3f, 224.1f), Pair(308.6f, 221.8f), Pair(310.3f, 218.3f), Pair(316.1f, 217.3f)), listOf(Pair(337.2f, 218.1f), Pair(337.2f, 218.1f)))
            ),
            MapZonePolygon(
                code = "659602",
                name = "Área metropolitana de Tenerife",
                isCoastal = false,
                labelX = 421.7f,
                labelY = 205.0f,
                polygons = listOf(listOf(Pair(395.9f, 204.0f), Pair(400.1f, 196.9f), Pair(405.3f, 193.8f), Pair(413.9f, 192.7f), Pair(415.1f, 189.3f), Pair(420.3f, 191.3f), Pair(424.6f, 190.1f), Pair(432.6f, 193.4f), Pair(444.3f, 190.2f), Pair(448.5f, 192.1f), Pair(450.0f, 196.4f), Pair(448.6f, 201.2f), Pair(437.8f, 204.4f), Pair(430.6f, 208.6f), Pair(431.8f, 207.2f), Pair(428.9f, 207.9f), Pair(426.4f, 213.4f), Pair(426.9f, 211.2f), Pair(426.0f, 213.4f), Pair(422.4f, 214.3f), Pair(415.1f, 220.7f), Pair(405.4f, 225.4f), Pair(403.6f, 232.7f), Pair(399.2f, 231.7f), Pair(390.9f, 223.2f), Pair(400.4f, 215.3f), Pair(395.9f, 204.0f)), listOf(Pair(444.2f, 189.8f), Pair(444.2f, 189.8f)))
            ),
            MapZonePolygon(
                code = "659603",
                name = "Este, sur y oeste de Tenerife",
                isCoastal = false,
                labelX = 355.4f,
                labelY = 256.5f,
                polygons = listOf(listOf(Pair(319.4f, 235.9f), Pair(325.1f, 232.9f), Pair(325.2f, 229.4f), Pair(330.0f, 229.6f), Pair(349.0f, 240.1f), Pair(347.0f, 242.7f), Pair(347.3f, 250.4f), Pair(353.0f, 253.7f), Pair(362.4f, 250.6f), Pair(369.6f, 246.1f), Pair(371.8f, 240.0f), Pair(380.4f, 235.8f), Pair(390.5f, 222.0f), Pair(398.3f, 231.0f), Pair(403.6f, 232.7f), Pair(404.3f, 236.6f), Pair(390.7f, 256.8f), Pair(389.9f, 263.5f), Pair(388.0f, 265.6f), Pair(389.2f, 267.3f), Pair(382.4f, 271.6f), Pair(376.5f, 278.9f), Pair(367.3f, 284.9f), Pair(367.1f, 287.3f), Pair(357.4f, 286.5f), Pair(349.7f, 289.9f), Pair(345.5f, 288.8f), Pair(342.8f, 290.4f), Pair(338.3f, 287.6f), Pair(338.4f, 280.8f), Pair(334.2f, 278.8f), Pair(334.8f, 272.8f), Pair(328.8f, 266.3f), Pair(325.0f, 255.2f), Pair(320.6f, 248.4f), Pair(319.8f, 242.3f), Pair(321.5f, 239.1f), Pair(319.4f, 235.9f)))
            ),
            MapZonePolygon(
                code = "659001C",
                name = "Costa - Norte de Gran Canaria",
                isCoastal = true,
                labelX = 547.9f,
                labelY = 272.7f,
                polygons = listOf(listOf(Pair(503.0f, 297.6f), Pair(465.9f, 250.7f), Pair(509.7f, 216.0f), Pair(543.1f, 222.1f), Pair(558.4f, 218.8f), Pair(583.0f, 221.7f), Pair(604.5f, 233.5f), Pair(613.1f, 242.2f), Pair(622.5f, 259.4f), Pair(562.3f, 307.1f), Pair(558.7f, 301.3f), Pair(560.9f, 293.6f), Pair(558.6f, 287.2f), Pair(560.8f, 285.6f), Pair(560.4f, 288.9f), Pair(562.7f, 283.3f), Pair(562.4f, 287.2f), Pair(563.9f, 282.2f), Pair(561.1f, 279.1f), Pair(556.9f, 282.3f), Pair(558.5f, 285.4f), Pair(551.8f, 288.6f), Pair(542.5f, 282.1f), Pair(530.2f, 282.9f), Pair(523.7f, 277.0f), Pair(518.6f, 279.1f), Pair(511.6f, 276.9f), Pair(513.5f, 279.8f), Pair(510.3f, 291.3f), Pair(503.0f, 297.6f)))
            ),
            MapZonePolygon(
                code = "659004C",
                name = "Costa - Este, sur y oeste de Gran Canaria",
                isCoastal = true,
                labelX = 525.5f,
                labelY = 337.9f,
                polygons = listOf(listOf(Pair(426.3f, 317.5f), Pair(433.9f, 296.9f), Pair(453.7f, 263.0f), Pair(465.9f, 250.7f), Pair(503.0f, 297.6f), Pair(489.2f, 303.2f), Pair(486.3f, 311.0f), Pair(485.3f, 322.4f), Pair(491.5f, 337.0f), Pair(509.1f, 355.0f), Pair(525.0f, 359.4f), Pair(530.5f, 353.9f), Pair(552.2f, 348.8f), Pair(555.7f, 341.2f), Pair(560.6f, 339.8f), Pair(562.5f, 326.5f), Pair(566.7f, 326.1f), Pair(563.2f, 322.5f), Pair(565.7f, 311.8f), Pair(560.1f, 305.4f), Pair(562.3f, 307.1f), Pair(622.5f, 259.4f), Pair(624.2f, 263.6f), Pair(629.4f, 334.1f), Pair(621.0f, 357.4f), Pair(607.3f, 379.8f), Pair(592.9f, 395.9f), Pair(573.6f, 406.3f), Pair(542.2f, 416.8f), Pair(529.3f, 419.8f), Pair(503.1f, 417.6f), Pair(480.0f, 405.2f), Pair(448.5f, 378.7f), Pair(439.6f, 369.4f), Pair(428.5f, 346.7f), Pair(426.3f, 317.5f)))
            ),
            MapZonePolygon(
                code = "659101C",
                name = "Costa - Lanzarote",
                isCoastal = true,
                labelX = 886.9f,
                labelY = 128.9f,
                polygons = listOf(listOf(Pair(901.5f, 223.5f), Pair(889.5f, 211.6f), Pair(871.0f, 200.3f), Pair(849.5f, 191.4f), Pair(815.0f, 184.4f), Pair(771.9f, 153.2f), Pair(780.4f, 148.2f), Pair(802.2f, 106.2f), Pair(812.3f, 96.2f), Pair(839.3f, 81.6f), Pair(843.3f, 63.2f), Pair(855.5f, 41.6f), Pair(875.5f, 26.4f), Pair(900.0f, 20.0f), Pair(930.9f, 25.5f), Pair(942.6f, 30.9f), Pair(961.3f, 47.9f), Pair(971.5f, 70.8f), Pair(972.0f, 90.7f), Pair(980.0f, 116.9f), Pair(976.5f, 140.7f), Pair(957.1f, 190.3f), Pair(950.1f, 199.7f), Pair(931.3f, 213.9f), Pair(901.5f, 223.5f)), listOf(Pair(835.4f, 179.1f), Pair(847.2f, 179.3f), Pair(849.6f, 183.3f), Pair(859.5f, 171.4f), Pair(875.0f, 170.6f), Pair(902.5f, 159.3f), Pair(910.8f, 141.5f), Pair(908.7f, 134.3f), Pair(915.1f, 130.1f), Pair(916.8f, 120.2f), Pair(909.6f, 114.0f), Pair(894.2f, 135.1f), Pair(885.7f, 131.0f), Pair(880.0f, 134.3f), Pair(876.0f, 132.5f), Pair(866.9f, 140.0f), Pair(858.8f, 139.6f), Pair(852.2f, 143.8f), Pair(845.3f, 151.2f), Pair(843.8f, 166.1f), Pair(834.3f, 173.1f), Pair(835.4f, 179.1f)), listOf(Pair(898.2f, 117.1f), Pair(903.5f, 116.1f), Pair(909.6f, 109.2f), Pair(904.1f, 103.8f), Pair(896.3f, 114.9f), Pair(898.2f, 117.1f)), listOf(Pair(903.3f, 86.6f), Pair(909.6f, 83.2f), Pair(903.8f, 81.2f), Pair(903.3f, 86.6f)), listOf(Pair(899.0f, 103.7f), Pair(900.5f, 100.7f), Pair(899.0f, 103.7f)))
            ),
            MapZonePolygon(
                code = "659201C",
                name = "Costa - Fuerteventura",
                isCoastal = true,
                labelX = 782.3f,
                labelY = 267.8f,
                polygons = listOf(listOf(Pair(771.9f, 153.2f), Pair(815.0f, 184.4f), Pair(849.5f, 191.4f), Pair(871.0f, 200.3f), Pair(889.5f, 211.6f), Pair(901.5f, 223.5f), Pair(897.3f, 256.8f), Pair(876.5f, 311.3f), Pair(871.0f, 322.2f), Pair(853.9f, 339.9f), Pair(831.2f, 349.8f), Pair(796.3f, 357.5f), Pair(778.2f, 373.4f), Pair(766.8f, 379.2f), Pair(741.6f, 383.6f), Pair(687.8f, 371.5f), Pair(668.0f, 357.9f), Pair(654.9f, 338.0f), Pair(650.5f, 314.9f), Pair(655.5f, 291.8f), Pair(664.9f, 273.2f), Pair(682.1f, 256.5f), Pair(704.6f, 247.4f), Pair(717.3f, 246.1f), Pair(751.4f, 176.5f), Pair(771.9f, 153.2f)), listOf(Pair(842.2f, 201.9f), Pair(843.6f, 196.5f), Pair(839.7f, 198.8f), Pair(842.2f, 201.9f)), listOf(Pair(713.8f, 315.6f), Pair(719.1f, 313.8f), Pair(743.2f, 322.3f), Pair(764.4f, 301.6f), Pair(800.2f, 296.9f), Pair(817.2f, 290.0f), Pair(831.2f, 263.5f), Pair(829.6f, 248.4f), Pair(838.0f, 235.5f), Pair(839.5f, 209.5f), Pair(834.8f, 199.6f), Pair(824.6f, 197.3f), Pair(808.6f, 202.8f), Pair(809.1f, 210.4f), Pair(803.6f, 225.0f), Pair(790.1f, 245.9f), Pair(781.7f, 252.0f), Pair(777.8f, 264.6f), Pair(770.8f, 270.7f), Pair(764.7f, 292.3f), Pair(739.9f, 307.2f), Pair(724.0f, 310.0f), Pair(717.3f, 307.4f), Pair(713.8f, 315.6f)))
            ),
            MapZonePolygon(
                code = "659303C",
                name = "Costa - Este de La Palma",
                isCoastal = true,
                labelX = 198.4f,
                labelY = 115.5f,
                polygons = listOf(listOf(Pair(173.8f, 63.1f), Pair(176.9f, 48.2f), Pair(204.1f, 56.8f), Pair(214.5f, 63.2f), Pair(230.6f, 81.3f), Pair(242.3f, 111.6f), Pair(245.1f, 123.4f), Pair(243.2f, 147.4f), Pair(227.1f, 180.8f), Pair(210.0f, 198.9f), Pair(164.5f, 171.3f), Pair(173.5f, 158.3f), Pair(172.8f, 142.4f), Pair(182.3f, 130.9f), Pair(175.6f, 111.5f), Pair(163.5f, 111.0f), Pair(173.8f, 63.1f)))
            ),
            MapZonePolygon(
                code = "659304C",
                name = "Costa - Oeste de La Palma",
                isCoastal = true,
                labelX = 138.3f,
                labelY = 140.1f,
                polygons = listOf(listOf(Pair(176.9f, 48.2f), Pair(163.5f, 111.0f), Pair(151.9f, 105.4f), Pair(142.9f, 109.9f), Pair(135.4f, 117.2f), Pair(134.5f, 122.1f), Pair(150.8f, 165.4f), Pair(153.0f, 181.1f), Pair(156.8f, 181.9f), Pair(164.5f, 171.3f), Pair(210.0f, 198.9f), Pair(170.6f, 241.7f), Pair(163.0f, 243.3f), Pair(122.4f, 234.7f), Pair(106.8f, 222.1f), Pair(94.8f, 201.0f), Pair(76.3f, 144.2f), Pair(73.5f, 120.8f), Pair(80.0f, 98.2f), Pair(111.2f, 59.1f), Pair(121.4f, 52.1f), Pair(144.9f, 44.5f), Pair(176.9f, 48.2f)))
            ),
            MapZonePolygon(
                code = "659401C",
                name = "Costa - La Gomera",
                isCoastal = true,
                labelX = 241.8f,
                labelY = 262.2f,
                polygons = listOf(listOf(Pair(187.1f, 294.5f), Pair(170.2f, 248.0f), Pair(170.6f, 241.7f), Pair(227.1f, 180.8f), Pair(249.7f, 176.9f), Pair(263.8f, 178.7f), Pair(270.1f, 203.1f), Pair(288.2f, 236.8f), Pair(298.3f, 266.1f), Pair(295.6f, 306.5f), Pair(287.5f, 324.4f), Pair(249.2f, 334.8f), Pair(225.1f, 332.8f), Pair(213.7f, 328.5f), Pair(194.6f, 314.1f), Pair(187.1f, 294.5f)), listOf(Pair(238.2f, 268.8f), Pair(246.7f, 275.4f), Pair(260.2f, 274.1f), Pair(273.4f, 264.5f), Pair(273.5f, 258.0f), Pair(259.3f, 242.9f), Pair(251.1f, 241.7f), Pair(248.7f, 238.2f), Pair(238.6f, 239.6f), Pair(232.5f, 248.7f), Pair(230.8f, 258.6f), Pair(238.2f, 268.8f)))
            ),
            MapZonePolygon(
                code = "659501C",
                name = "Costa - El Hierro",
                isCoastal = true,
                labelX = 103.2f,
                labelY = 309.4f,
                polygons = listOf(listOf(Pair(122.4f, 234.7f), Pair(163.0f, 243.3f), Pair(170.2f, 248.0f), Pair(191.5f, 309.9f), Pair(169.4f, 358.0f), Pair(155.1f, 376.8f), Pair(134.5f, 389.0f), Pair(110.8f, 392.9f), Pair(87.2f, 387.9f), Pair(42.8f, 361.7f), Pair(27.7f, 344.1f), Pair(23.0f, 333.6f), Pair(20.0f, 310.9f), Pair(28.6f, 278.7f), Pair(44.3f, 258.9f), Pair(54.9f, 251.8f), Pair(92.2f, 238.9f), Pair(122.4f, 234.7f)), listOf(Pair(110.5f, 331.8f), Pair(113.7f, 330.2f), Pair(117.8f, 317.0f), Pair(123.2f, 315.4f), Pair(132.2f, 303.2f), Pair(127.7f, 293.9f), Pair(114.1f, 297.2f), Pair(114.3f, 301.4f), Pair(105.2f, 307.5f), Pair(98.7f, 308.5f), Pair(89.7f, 303.9f), Pair(84.9f, 306.3f), Pair(83.2f, 314.5f), Pair(100.5f, 320.0f), Pair(110.5f, 331.8f)), listOf(Pair(113.7f, 297.0f), Pair(113.7f, 297.0f)))
            ),
            MapZonePolygon(
                code = "659601C",
                name = "Costa - Norte de Tenerife",
                isCoastal = true,
                labelX = 325.1f,
                labelY = 202.9f,
                polygons = listOf(listOf(Pair(268.2f, 196.6f), Pair(263.8f, 178.7f), Pair(292.7f, 160.4f), Pair(313.7f, 156.1f), Pair(358.1f, 154.5f), Pair(363.6f, 150.4f), Pair(395.9f, 204.0f), Pair(380.8f, 215.0f), Pair(364.6f, 218.1f), Pair(352.7f, 215.3f), Pair(338.9f, 219.6f), Pair(325.5f, 214.0f), Pair(310.3f, 218.3f), Pair(308.6f, 221.8f), Pair(313.3f, 224.1f), Pair(319.4f, 235.9f), Pair(290.9f, 243.5f), Pair(268.2f, 196.6f)), listOf(Pair(336.9f, 217.8f), Pair(336.9f, 217.8f)))
            ),
            MapZonePolygon(
                code = "659602C",
                name = "Costa - Área metropolitana de Tenerife",
                isCoastal = true,
                labelX = 436.3f,
                labelY = 188.5f,
                polygons = listOf(listOf(Pair(403.6f, 232.7f), Pair(405.4f, 225.4f), Pair(426.4f, 213.4f), Pair(428.9f, 207.9f), Pair(448.6f, 201.2f), Pair(448.5f, 192.1f), Pair(444.3f, 190.2f), Pair(432.6f, 193.4f), Pair(415.1f, 189.3f), Pair(413.9f, 192.7f), Pair(400.1f, 196.9f), Pair(395.9f, 204.0f), Pair(363.6f, 150.4f), Pair(388.1f, 133.8f), Pair(414.6f, 128.0f), Pair(452.0f, 128.3f), Pair(463.8f, 130.8f), Pair(484.9f, 142.1f), Pair(508.6f, 173.2f), Pair(513.3f, 196.6f), Pair(509.7f, 216.0f), Pair(453.7f, 263.0f), Pair(403.6f, 232.7f)), listOf(Pair(443.8f, 189.5f), Pair(443.8f, 189.5f)))
            ),
            MapZonePolygon(
                code = "659603C",
                name = "Costa - Este, sur y oeste de Tenerife",
                isCoastal = true,
                labelX = 354.7f,
                labelY = 284.9f,
                polygons = listOf(listOf(Pair(290.9f, 243.5f), Pair(319.9f, 236.1f), Pair(320.6f, 248.4f), Pair(334.8f, 272.8f), Pair(338.3f, 287.6f), Pair(342.8f, 290.4f), Pair(357.4f, 286.5f), Pair(366.1f, 288.0f), Pair(389.2f, 267.3f), Pair(390.7f, 256.8f), Pair(403.8f, 239.0f), Pair(403.6f, 232.7f), Pair(453.7f, 263.0f), Pair(433.9f, 296.9f), Pair(426.3f, 317.5f), Pair(400.2f, 339.6f), Pair(379.5f, 347.9f), Pair(328.9f, 349.5f), Pair(305.5f, 340.9f), Pair(287.5f, 324.4f), Pair(295.6f, 306.5f), Pair(298.3f, 274.2f), Pair(290.9f, 243.5f)))
            ),
        )
    }

    fun isPointInPolygon(px: Float, py: Float, poly: List<Pair<Float, Float>>): Boolean {
        var inside = false
        var j = poly.size - 1
        for (i in poly.indices) {
            val xi = poly[i].first; val yi = poly[i].second
            val xj = poly[j].first; val yj = poly[j].second
            val intersect = ((yi > py) != (yj > py)) && (px < (xj - xi) * (py - yi) / (yj - yi) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    fun findZoneAt(px: Float, py: Float): MapZonePolygon? {
        // Prioritize terrestrial zones (on top of coastal buffers)
        for (z in ZONES.filter { !it.isCoastal }) {
            for (poly in z.polygons) {
                if (isPointInPolygon(px, py, poly)) return z
            }
        }
        // Check coastal buffers
        for (z in ZONES.filter { it.isCoastal }) {
            for (poly in z.polygons) {
                if (isPointInPolygon(px, py, poly)) return z
            }
        }
        return null
    }
}