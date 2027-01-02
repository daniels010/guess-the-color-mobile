package com.danielsouza.guessthecolor.core.catalog

import androidx.annotation.DrawableRes
import com.danielsouza.guessthecolor.R

enum class ArtPeriodId(
    val id: String,
    val displayName: String,
    val eraLabel: String,
    val subtitle: String,
    val baseLevelOffset: Int,
    val paletteColors: List<Long>
) {
    RENASCIMENTO(
        id = "renascimento",
        displayName = "Renascimento",
        eraLabel = "Séc. XV – XVI",
        subtitle = "Harmonia, perspectiva e luz clássica",
        baseLevelOffset = 0,
        paletteColors = listOf(0xFF9E3B2B, 0xFFC59B43, 0xFF2B4C7E, 0xFF4A6B4E)
    ),
    BARROCO(
        id = "barroco",
        displayName = "Barroco",
        eraLabel = "Séc. XVII",
        subtitle = "Chiaroscuro dramático e ouro profundo",
        baseLevelOffset = 100,
        paletteColors = listOf(0xFF5C1E16, 0xFFB8862D, 0xFF241D18, 0xFF7D5333)
    ),
    ROMANTISMO(
        id = "romantismo",
        displayName = "Romantismo",
        eraLabel = "Séc. XVIII – XIX",
        subtitle = "Tempestades, paixão e horizontes sublimes",
        baseLevelOffset = 200,
        paletteColors = listOf(0xFF355070, 0xFFB56576, 0xFFE56B6F, 0xFFEAAC8B)
    ),
    IMPRESSIONISMO(
        id = "impressionismo",
        displayName = "Impressionismo",
        eraLabel = "1860 – 1890",
        subtitle = "Pinceladas soltas e luz ao ar livre",
        baseLevelOffset = 300,
        paletteColors = listOf(0xFF5B8FB9, 0xFFE6B89C, 0xFF9BC53D, 0xFFF4D35E)
    ),
    POS_IMPRESSIONISMO(
        id = "pos_impressionismo",
        displayName = "Pós-Impressionismo",
        eraLabel = "1886 – 1905",
        subtitle = "Cores intensas, emoção e forma expressiva",
        baseLevelOffset = 400,
        paletteColors = listOf(0xFF1D3557, 0xFFF4C430, 0xFF2A9D8F, 0xFFE76F51)
    ),
    ARTE_MODERNA(
        id = "arte_moderna",
        displayName = "Arte Moderna",
        eraLabel = "Séc. XX",
        subtitle = "Vanguardas, abstração e ruptura cromática",
        baseLevelOffset = 500,
        paletteColors = listOf(0xFFD62828, 0xFF003049, 0xFFF77F00, 0xFFFCBF49)
    )
}

data class ArtworkInfo(
    val id: String,
    val period: ArtPeriodId,
    val phaseNumber: Int,
    val title: String,
    val artist: String,
    val year: String,
    val dimensions: String,
    val museum: String,
    @DrawableRes val drawableRes: Int,
    val story: String = ""
) {
    /**
     * Chave estável para salvar progresso no Room (LevelProgressEntity) sem alterar o schema v1:
     * Renascimento = 1..60, Barroco = 101..160, etc.
     */
    val storageLevelNumber: Int
        get() = period.baseLevelOffset + phaseNumber

    val subtitleLine: String
        get() = "$artist · $year"
}

object ArtworkCatalog {

    val renaissanceArtworks: List<ArtworkInfo> = listOf(
        ArtworkInfo(
            id = "art_ren_01_mona_lisa",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 1,
            title = "Mona Lisa",
            artist = "Leonardo da Vinci",
            year = "1503–1519",
            dimensions = "77 × 53 cm",
            museum = "Museu do Louvre, Paris",
            drawableRes = R.drawable.art_ren_01_mona_lisa,
            story = "Poucos sorrisos despertaram tanta curiosidade quanto o de Mona Lisa. Pintada por Leonardo da Vinci entre 1503 e 1519, durante o Renascimento, retrata Lisa Gherardini, esposa de um comerciante florentino. Uma mulher aparentemente comum, mas cujo retrato ultrapassou o próprio tempo.\n\n" +
                "Leonardo dedicou anos à pintura, utilizando o sfumato, técnica que mistura luz e sombra suavemente, dando ao rosto uma naturalidade impressionante. Pintada a óleo sobre madeira de álamo, mede 77 × 53 centímetros e encontra-se no Museu do Louvre, em Paris, onde continua recebendo admiradores que tentam decifrar seu sorriso e sustentar seu olhar."
        ),
        ArtworkInfo(
            id = "art_ren_02_criacao_de_adao",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 2,
            title = "A Criação de Adão",
            artist = "Michelangelo Buonarroti",
            year = "1508–1512",
            dimensions = "Afresco no teto",
            museum = "Capela Sistina, Vaticano",
            drawableRes = R.drawable.art_ren_02_criacao_de_adao
        ),
        ArtworkInfo(
            id = "art_ren_03_nascimento_de_venus",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 3,
            title = "O Nascimento de Vênus",
            artist = "Sandro Botticelli",
            year = "c. 1485",
            dimensions = "172,5 × 278,5 cm",
            museum = "Galleria degli Uffizi, Florença",
            drawableRes = R.drawable.art_ren_03_nascimento_de_venus
        ),
        ArtworkInfo(
            id = "art_ren_04_madona_sistina",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 4,
            title = "A Madona Sistina",
            artist = "Rafael Sanzio",
            year = "1512–1513",
            dimensions = "269,5 × 201 cm",
            museum = "Gemäldegalerie Alte Meister, Dresden",
            drawableRes = R.drawable.art_ren_04_madona_sistina
        ),
        ArtworkInfo(
            id = "art_ren_05_federico_montefeltro",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 5,
            title = "Federico da Montefeltro",
            artist = "Piero della Francesca",
            year = "c. 1473–1475",
            dimensions = "47 × 33 cm",
            museum = "Galleria degli Uffizi, Florença",
            drawableRes = R.drawable.art_ren_05_federico_montefeltro
        ),
        ArtworkInfo(
            id = "art_ren_06_ultima_ceia",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 6,
            title = "A Última Ceia",
            artist = "Leonardo da Vinci",
            year = "1494–1498",
            dimensions = "460 × 880 cm",
            museum = "Santa Maria delle Grazie, Milão",
            drawableRes = R.drawable.art_ren_06_ultima_ceia
        ),
        ArtworkInfo(
            id = "art_ren_07_tormento_santo_antao",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 7,
            title = "O Tormento de Santo Antão",
            artist = "Michelangelo Buonarroti",
            year = "c. 1487–1488",
            dimensions = "47 × 34,9 cm",
            museum = "Kimbell Art Museum, Fort Worth",
            drawableRes = R.drawable.art_ren_07_tormento_santo_antao
        ),
        ArtworkInfo(
            id = "art_ren_08_marte_venus_amor",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 8,
            title = "Marte e Vênus Unidos pelo Amor",
            artist = "Paolo Veronese",
            year = "década de 1570",
            dimensions = "205,7 × 161 cm",
            museum = "The Metropolitan Museum of Art, Nova York",
            drawableRes = R.drawable.art_ren_08_marte_venus_amor
        ),
        ArtworkInfo(
            id = "art_ren_09_jardim_delicias_terrenas",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 9,
            title = "O Jardim das Delícias Terrenas",
            artist = "Hieronymus Bosch",
            year = "c. 1490–1500",
            dimensions = "220 × 389 cm",
            museum = "Museu do Prado, Madri",
            drawableRes = R.drawable.art_ren_09_jardim_delicias_terrenas
        ),
        ArtworkInfo(
            id = "art_ren_10_dama_com_arminho",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 10,
            title = "Dama com Arminho",
            artist = "Leonardo da Vinci",
            year = "c. 1489–1491",
            dimensions = "54 × 39 cm",
            museum = "Museu Czartoryski, Cracóvia",
            drawableRes = R.drawable.art_ren_10_dama_com_arminho
        ),
        ArtworkInfo(
            id = "art_ren_11_cacadores_na_neve",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 11,
            title = "Os Caçadores na Neve",
            artist = "Pieter Bruegel, o Velho",
            year = "1565",
            dimensions = "117 × 162 cm",
            museum = "Kunsthistorisches Museum, Viena",
            drawableRes = R.drawable.art_ren_11_cacadores_na_neve
        ),
        ArtworkInfo(
            id = "art_ren_12_escola_de_atenas",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 12,
            title = "A Escola de Atenas",
            artist = "Rafael Sanzio",
            year = "1509–1511",
            dimensions = "500 × 770 cm",
            museum = "Palácio Apostólico, Vaticano",
            drawableRes = R.drawable.art_ren_12_escola_de_atenas
        ),
        ArtworkInfo(
            id = "art_ren_13_venus_de_urbino",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 13,
            title = "Vênus de Urbino",
            artist = "Ticiano",
            year = "1538",
            dimensions = "119 × 165 cm",
            museum = "Galleria degli Uffizi, Florença",
            drawableRes = R.drawable.art_ren_13_venus_de_urbino
        ),
        ArtworkInfo(
            id = "art_ren_14_primavera",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 14,
            title = "Primavera",
            artist = "Sandro Botticelli",
            year = "c. 1477–1482",
            dimensions = "203 × 314 cm",
            museum = "Galleria degli Uffizi, Florença",
            drawableRes = R.drawable.art_ren_14_primavera
        ),
        ArtworkInfo(
            id = "art_ren_15_proverbios_neerlandeses",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 15,
            title = "Provérbios Neerlandeses",
            artist = "Pieter Bruegel, o Velho",
            year = "1559",
            dimensions = "117 × 163 cm",
            museum = "Gemäldegalerie, Berlim",
            drawableRes = R.drawable.art_ren_15_proverbios_neerlandeses
        ),
        ArtworkInfo(
            id = "art_ren_16_os_embaixadores",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 16,
            title = "Os Embaixadores",
            artist = "Hans Holbein, o Jovem",
            year = "1533",
            dimensions = "207 × 209 cm",
            museum = "National Gallery, Londres",
            drawableRes = R.drawable.art_ren_16_os_embaixadores
        ),
        ArtworkInfo(
            id = "art_ren_17_transfiguracao",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 17,
            title = "A Transfiguração",
            artist = "Rafael Sanzio",
            year = "1516–1520",
            dimensions = "405 × 278 cm",
            museum = "Pinacoteca Vaticana, Vaticano",
            drawableRes = R.drawable.art_ren_17_transfiguracao
        ),
        ArtworkInfo(
            id = "art_ren_18_anunciacao_fra_angelico",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 18,
            title = "A Anunciação",
            artist = "Fra Angelico",
            year = "c. 1440–1445",
            dimensions = "230 × 321 cm",
            museum = "Museu de San Marco, Florença",
            drawableRes = R.drawable.art_ren_18_anunciacao_fra_angelico
        ),
        ArtworkInfo(
            id = "art_ren_19_venus_adormecida",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 19,
            title = "A Vênus Adormecida",
            artist = "Giorgione",
            year = "c. 1508–1510",
            dimensions = "108,5 × 175 cm",
            museum = "Gemäldegalerie Alte Meister, Dresden",
            drawableRes = R.drawable.art_ren_19_venus_adormecida
        ),
        ArtworkInfo(
            id = "art_ren_20_cristo_entre_doutores",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 20,
            title = "Cristo entre os Doutores",
            artist = "Albrecht Dürer",
            year = "1506",
            dimensions = "65 × 80 cm",
            museum = "Museu Thyssen-Bornemisza, Madri",
            drawableRes = R.drawable.art_ren_20_cristo_entre_doutores
        ),
        ArtworkInfo(
            id = "art_ren_21_juizo_final",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 21,
            title = "O Juízo Final",
            artist = "Michelangelo Buonarroti",
            year = "1536–1541",
            dimensions = "1370 × 1220 cm",
            museum = "Capela Sistina, Vaticano",
            drawableRes = R.drawable.art_ren_21_juizo_final
        ),
        ArtworkInfo(
            id = "art_ren_22_carro_de_feno",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 22,
            title = "O Tríptico do Carro de Feno",
            artist = "Hieronymus Bosch",
            year = "c. 1510–1516",
            dimensions = "135 × 200 cm",
            museum = "Museu do Prado, Madri",
            drawableRes = R.drawable.art_ren_22_carro_de_feno
        ),
        ArtworkInfo(
            id = "art_ren_23_adoracao_dos_magos",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 23,
            title = "A Adoração dos Magos",
            artist = "Sandro Botticelli",
            year = "c. 1475",
            dimensions = "111 × 134 cm",
            museum = "National Gallery of Art, Washington",
            drawableRes = R.drawable.art_ren_23_adoracao_dos_magos
        ),
        ArtworkInfo(
            id = "art_ren_24_torre_de_babel",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 24,
            title = "A Torre de Babel",
            artist = "Pieter Bruegel, o Velho",
            year = "1563",
            dimensions = "114 × 155 cm",
            museum = "Kunsthistorisches Museum, Viena",
            drawableRes = R.drawable.art_ren_24_torre_de_babel
        ),
        ArtworkInfo(
            id = "art_ren_25_a_tempestade",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 25,
            title = "A Tempestade",
            artist = "Giorgione",
            year = "c. 1506–1508",
            dimensions = "82 × 73 cm",
            museum = "Gallerie dell'Accademia, Veneza",
            drawableRes = R.drawable.art_ren_25_a_tempestade
        ),
        ArtworkInfo(
            id = "art_ren_26_calunia_de_apeles",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 26,
            title = "A Calúnia de Apeles",
            artist = "Sandro Botticelli",
            year = "c. 1494–1495",
            dimensions = "62 × 91 cm",
            museum = "Galleria degli Uffizi, Florença",
            drawableRes = R.drawable.art_ren_26_calunia_de_apeles
        ),
        ArtworkInfo(
            id = "art_ren_27_anunciacao_da_vinci",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 27,
            title = "A Anunciação",
            artist = "Leonardo da Vinci",
            year = "c. 1472–1475",
            dimensions = "98 × 217 cm",
            museum = "Galleria degli Uffizi, Florença",
            drawableRes = R.drawable.art_ren_27_anunciacao_da_vinci
        ),
        ArtworkInfo(
            id = "art_ren_28_tentacao_santo_antao",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 28,
            title = "A Tentação de Santo Antão",
            artist = "Hieronymus Bosch",
            year = "c. 1500–1510",
            dimensions = "131 × 238 cm",
            museum = "Museu Nacional de Arte Antiga, Lisboa",
            drawableRes = R.drawable.art_ren_28_tentacao_santo_antao
        ),
        ArtworkInfo(
            id = "art_ren_29_assuncao_da_virgem",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 29,
            title = "A Assunção da Virgem",
            artist = "Ticiano",
            year = "1516–1518",
            dimensions = "690 × 360 cm",
            museum = "Basílica de Santa Maria Gloriosa dei Frari, Veneza",
            drawableRes = R.drawable.art_ren_29_assuncao_da_virgem
        ),
        ArtworkInfo(
            id = "art_ren_30_procissao_dos_magos",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 30,
            title = "A Procissão dos Magos",
            artist = "Benozzo Gozzoli",
            year = "c. 1459–1461",
            dimensions = "Ciclo de afrescos",
            museum = "Palazzo Medici Riccardi, Florença",
            drawableRes = R.drawable.art_ren_30_procissao_dos_magos
        ),
        ArtworkInfo(
            id = "art_ren_31_triunfo_da_morte",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 31,
            title = "O Triunfo da Morte",
            artist = "Pieter Bruegel, o Velho",
            year = "c. 1562",
            dimensions = "117 × 162 cm",
            museum = "Museu do Prado, Madri",
            drawableRes = R.drawable.art_ren_31_triunfo_da_morte
        ),
        ArtworkInfo(
            id = "art_ren_32_susana_e_anciaos",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 32,
            title = "Susana e os Anciãos",
            artist = "Tintoretto",
            year = "1555–1556",
            dimensions = "147 × 194 cm",
            museum = "Kunsthistorisches Museum, Viena",
            drawableRes = R.drawable.art_ren_32_susana_e_anciaos
        ),
        ArtworkInfo(
            id = "art_ren_33_sagrada_familia_tondo_doni",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 33,
            title = "A Sagrada Família (Tondo Doni)",
            artist = "Michelangelo Buonarroti",
            year = "c. 1506–1508",
            dimensions = "120 cm de diâmetro",
            museum = "Galleria degli Uffizi, Florença",
            drawableRes = R.drawable.art_ren_33_sagrada_familia_tondo_doni
        ),
        ArtworkInfo(
            id = "art_ren_34_sao_joao_batista",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 34,
            title = "São João Batista",
            artist = "Leonardo da Vinci",
            year = "c. 1513–1516",
            dimensions = "69 × 57 cm",
            museum = "Museu do Louvre, Paris",
            drawableRes = R.drawable.art_ren_34_sao_joao_batista
        ),
        ArtworkInfo(
            id = "art_ren_35_lamentacao_cristo_morto",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 35,
            title = "A Lamentação sobre o Cristo Morto",
            artist = "Andrea Mantegna",
            year = "c. 1480",
            dimensions = "68 × 81 cm",
            museum = "Pinacoteca di Brera, Milão",
            drawableRes = R.drawable.art_ren_35_lamentacao_cristo_morto
        ),
        ArtworkInfo(
            id = "art_ren_36_batalha_alexandre_isso",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 36,
            title = "A Batalha de Alexandre em Isso",
            artist = "Albrecht Altdorfer",
            year = "1529",
            dimensions = "158 × 120 cm",
            museum = "Alte Pinakothek, Munique",
            drawableRes = R.drawable.art_ren_36_batalha_alexandre_isso
        ),
        ArtworkInfo(
            id = "art_ren_37_adoracao_da_trindade",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 37,
            title = "A Adoração da Trindade",
            artist = "Albrecht Dürer",
            year = "1511",
            dimensions = "135 × 123 cm",
            museum = "Kunsthistorisches Museum, Viena",
            drawableRes = R.drawable.art_ren_37_adoracao_da_trindade
        ),
        ArtworkInfo(
            id = "art_ren_38_natividade_mistica",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 38,
            title = "A Natividade Mística",
            artist = "Sandro Botticelli",
            year = "1500",
            dimensions = "109 × 75 cm",
            museum = "National Gallery, Londres",
            drawableRes = R.drawable.art_ren_38_natividade_mistica
        ),
        ArtworkInfo(
            id = "art_ren_39_madonna_della_seggiola",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 39,
            title = "A Madonna della Seggiola",
            artist = "Rafael Sanzio",
            year = "c. 1513–1514",
            dimensions = "71 cm de diâmetro",
            museum = "Palazzo Pitti, Florença",
            drawableRes = R.drawable.art_ren_39_madonna_della_seggiola
        ),
        ArtworkInfo(
            id = "art_ren_40_batalha_san_romano",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 40,
            title = "A Batalha de San Romano",
            artist = "Paolo Uccello",
            year = "c. 1438–1440",
            dimensions = "182 × 320 cm",
            museum = "National Gallery, Londres",
            drawableRes = R.drawable.art_ren_40_batalha_san_romano
        ),
        ArtworkInfo(
            id = "art_ren_41_santissima_trindade",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 41,
            title = "A Santíssima Trindade",
            artist = "Masaccio",
            year = "c. 1425–1427",
            dimensions = "667 × 317 cm",
            museum = "Santa Maria Novella, Florença",
            drawableRes = R.drawable.art_ren_41_santissima_trindade
        ),
        ArtworkInfo(
            id = "art_ren_42_concerto_campestre",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 42,
            title = "Concerto Campestre",
            artist = "Ticiano",
            year = "c. 1509–1510",
            dimensions = "105 × 137 cm",
            museum = "Museu do Louvre, Paris",
            drawableRes = R.drawable.art_ren_42_concerto_campestre
        ),
        ArtworkInfo(
            id = "art_ren_43_virgem_menino_santa_ana",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 43,
            title = "A Virgem e o Menino com Santa Ana",
            artist = "Leonardo da Vinci",
            year = "c. 1503–1519",
            dimensions = "168 × 130 cm",
            museum = "Museu do Louvre, Paris",
            drawableRes = R.drawable.art_ren_43_virgem_menino_santa_ana
        ),
        ArtworkInfo(
            id = "art_ren_44_casamento_campones",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 44,
            title = "O Casamento Camponês",
            artist = "Pieter Bruegel, o Velho",
            year = "c. 1567",
            dimensions = "114 × 164 cm",
            museum = "Kunsthistorisches Museum, Viena",
            drawableRes = R.drawable.art_ren_44_casamento_campones
        ),
        ArtworkInfo(
            id = "art_ren_45_venus_e_marte",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 45,
            title = "Vênus e Marte",
            artist = "Sandro Botticelli",
            year = "c. 1483",
            dimensions = "69 × 173 cm",
            museum = "National Gallery, Londres",
            drawableRes = R.drawable.art_ren_45_venus_e_marte
        ),
        ArtworkInfo(
            id = "art_ren_46_jupiter_e_io",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 46,
            title = "Júpiter e Io",
            artist = "Correggio",
            year = "c. 1531–1532",
            dimensions = "163 × 70 cm",
            museum = "Kunsthistorisches Museum, Viena",
            drawableRes = R.drawable.art_ren_46_jupiter_e_io
        ),
        ArtworkInfo(
            id = "art_ren_47_madona_do_pintassilgo",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 47,
            title = "A Madona do Pintassilgo",
            artist = "Rafael Sanzio",
            year = "c. 1505–1506",
            dimensions = "107 × 77 cm",
            museum = "Galleria degli Uffizi, Florença",
            drawableRes = R.drawable.art_ren_47_madona_do_pintassilgo
        ),
        ArtworkInfo(
            id = "art_ren_48_descida_da_cruz",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 48,
            title = "A Descida da Cruz",
            artist = "Rogier van der Weyden",
            year = "c. 1435",
            dimensions = "220 × 262 cm",
            museum = "Museu do Prado, Madri",
            drawableRes = R.drawable.art_ren_48_descida_da_cruz
        ),
        ArtworkInfo(
            id = "art_ren_49_casal_arnolfini",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 49,
            title = "O Casal Arnolfini",
            artist = "Jan van Eyck",
            year = "1434",
            dimensions = "82,2 × 60 cm",
            museum = "National Gallery, Londres",
            drawableRes = R.drawable.art_ren_49_casal_arnolfini
        ),
        ArtworkInfo(
            id = "art_ren_50_retabulo_de_gante",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 50,
            title = "O Retábulo de Gante",
            artist = "Hubert e Jan van Eyck",
            year = "1432",
            dimensions = "350 × 461 cm",
            museum = "Catedral de São Bavão, Gante",
            drawableRes = R.drawable.art_ren_50_retabulo_de_gante
        ),
        ArtworkInfo(
            id = "art_ren_51_flagelacao_de_cristo",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 51,
            title = "A Flagelação de Cristo",
            artist = "Piero della Francesca",
            year = "c. 1455–1460",
            dimensions = "58,4 × 81,5 cm",
            museum = "Galleria Nazionale delle Marche, Urbino",
            drawableRes = R.drawable.art_ren_51_flagelacao_de_cristo
        ),
        ArtworkInfo(
            id = "art_ren_52_batismo_de_cristo",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 52,
            title = "O Batismo de Cristo",
            artist = "Andrea del Verrocchio & Leonardo da Vinci",
            year = "c. 1472–1475",
            dimensions = "177 × 151 cm",
            museum = "Galleria degli Uffizi, Florença",
            drawableRes = R.drawable.art_ren_52_batismo_de_cristo
        ),
        ArtworkInfo(
            id = "art_ren_53_autorretrato_26_anos",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 53,
            title = "Autorretrato aos 26 Anos",
            artist = "Albrecht Dürer",
            year = "1498",
            dimensions = "52 × 41 cm",
            museum = "Museu do Prado, Madri",
            drawableRes = R.drawable.art_ren_53_autorretrato_26_anos
        ),
        ArtworkInfo(
            id = "art_ren_54_a_natividade",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 54,
            title = "A Natividade",
            artist = "Piero della Francesca",
            year = "c. 1470–1475",
            dimensions = "124,4 × 122,6 cm",
            museum = "National Gallery, Londres",
            drawableRes = R.drawable.art_ren_54_a_natividade
        ),
        ArtworkInfo(
            id = "art_ren_55_agonia_no_jardim",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 55,
            title = "A Agonia no Jardim",
            artist = "Andrea Mantegna",
            year = "c. 1458–1460",
            dimensions = "62,9 × 80 cm",
            museum = "National Gallery, Londres",
            drawableRes = R.drawable.art_ren_55_agonia_no_jardim
        ),
        ArtworkInfo(
            id = "art_ren_56_sao_sebastiao",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 56,
            title = "São Sebastião",
            artist = "Pietro Perugino",
            year = "c. 1490",
            dimensions = "176 × 116 cm",
            museum = "Museu do Louvre, Paris",
            drawableRes = R.drawable.art_ren_56_sao_sebastiao
        ),
        ArtworkInfo(
            id = "art_ren_57_ressurreicao_de_cristo",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 57,
            title = "A Ressurreição de Cristo",
            artist = "Piero della Francesca",
            year = "c. 1463–1465",
            dimensions = "225 × 200 cm",
            museum = "Museo Civico, Sansepolcro",
            drawableRes = R.drawable.art_ren_57_ressurreicao_de_cristo
        ),
        ArtworkInfo(
            id = "art_ren_58_ginevra_de_benci",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 58,
            title = "Ginevra de' Benci",
            artist = "Leonardo da Vinci",
            year = "c. 1474–1478",
            dimensions = "38,8 × 36,7 cm",
            museum = "National Gallery of Art, Washington",
            drawableRes = R.drawable.art_ren_58_ginevra_de_benci
        ),
        ArtworkInfo(
            id = "art_ren_59_baco_e_ariadne",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 59,
            title = "Baco e Ariadne",
            artist = "Ticiano",
            year = "1520–1523",
            dimensions = "176,5 × 191 cm",
            museum = "National Gallery, Londres",
            drawableRes = R.drawable.art_ren_59_baco_e_ariadne
        ),
        ArtworkInfo(
            id = "art_ren_60_madona_ansidei",
            period = ArtPeriodId.RENASCIMENTO,
            phaseNumber = 60,
            title = "A Madona Ansidei",
            artist = "Rafael Sanzio",
            year = "1505",
            dimensions = "216,8 × 147,6 cm",
            museum = "National Gallery, Londres",
            drawableRes = R.drawable.art_ren_60_madona_ansidei
        )
    )

    /**
     * Obras extras já prontas fora do Renascimento para enriquecer o pool do Multiplayer
     * enquanto os outros períodos ainda estão marcados como "Em breve" no Modo História.
     */
    private val extraMultiplayerArtworks: List<ArtworkInfo> = listOf(
        ArtworkInfo(
            id = "pos_01_noite_estrelada",
            period = ArtPeriodId.POS_IMPRESSIONISMO,
            phaseNumber = 1,
            title = "A Noite Estrelada",
            artist = "Vincent van Gogh",
            year = "1889",
            dimensions = "73,7 × 92,1 cm",
            museum = "MoMA, Nova York",
            drawableRes = R.drawable.art_starry_night
        )
    )

    fun periods(): List<ArtPeriodId> = ArtPeriodId.entries

    /**
     * Retorna as fases do Modo História para o período.
     * Períodos ainda vazios retornam lista vazia e aparecem como "Em breve".
     */
    fun storyArtworksByPeriod(period: ArtPeriodId): List<ArtworkInfo> = when (period) {
        ArtPeriodId.RENASCIMENTO -> renaissanceArtworks
        else -> emptyList()
    }

    fun isPeriodAvailable(period: ArtPeriodId): Boolean =
        storyArtworksByPeriod(period).isNotEmpty()

    /**
     * Pool global do Multiplayer: reúne automaticamente todas as obras com imagem pronta
     * de qualquer período.
     */
    fun multiplayerPool(): List<ArtworkInfo> =
        renaissanceArtworks + extraMultiplayerArtworks

    fun findNextInPeriod(current: ArtworkInfo): ArtworkInfo? {
        val list = storyArtworksByPeriod(current.period)
        val idx = list.indexOfFirst { it.id == current.id }
        return if (idx in 0 until list.lastIndex) list[idx + 1] else null
    }
}
