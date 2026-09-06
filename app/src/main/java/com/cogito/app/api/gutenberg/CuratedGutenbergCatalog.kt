package com.cogito.app.api.gutenberg

data class CuratedBook(
    val id: Int,
    val title: String,
    val author: String,
    val category: String,
    val description: String,
    val keywords: List<String>,
    val downloadCount: Int
) {
    fun toGutenbergBookItem(): GutenbergBookItem {
        return GutenbergBookItem(
            id = id,
            title = title,
            authors = listOf(GutenbergAuthor(name = author)),
            languages = listOf("en"),
            downloadCount = downloadCount,
            formats = mapOf(
                "text/plain; charset=utf-8" to "https://www.gutenberg.org/cache/epub/$id/pg$id.txt",
                "text/plain" to "https://www.gutenberg.org/ebooks/$id.txt.utf-8",
                "image/jpeg" to "https://www.gutenberg.org/cache/epub/$id/pg$id.cover.medium.jpg"
            )
        )
    }
}

object CuratedGutenbergCatalog {
    val curatedBooks = listOf(
        CuratedBook(
            id = 2680,
            title = "Meditations",
            author = "Marcus Aurelius",
            category = "Stoicism",
            description = "Personal journal of the Roman Emperor on resilience, duty, and inner peace.",
            keywords = listOf("meditations", "marcus", "aurelius", "stoic", "stoicism", "philosophy", "roman"),
            downloadCount = 64257
        ),
        CuratedBook(
            id = 1497,
            title = "The Republic",
            author = "Plato",
            category = "Philosophy",
            description = "Foundational dialogue on justice, the philosopher-king, and the allegory of the cave.",
            keywords = listOf("republic", "plato", "philosophy", "socrates", "justice", "cave"),
            downloadCount = 45100
        ),
        CuratedBook(
            id = 132,
            title = "The Art of War",
            author = "Sun Tzu",
            category = "Strategy",
            description = "Timeless ancient treatise on conflict resolution, tactics, deception, and victory.",
            keywords = listOf("art of war", "sun tzu", "strategy", "military", "tactics"),
            downloadCount = 38900
        ),
        CuratedBook(
            id = 1342,
            title = "Pride and Prejudice",
            author = "Jane Austen",
            category = "Classics",
            description = "Masterpiece of social satire, sparkling wit, romance, and self-delusion.",
            keywords = listOf("pride and prejudice", "jane austen", "darcy", "elizabeth bennet", "romance", "classics"),
            downloadCount = 72100
        ),
        CuratedBook(
            id = 84,
            title = "Frankenstein",
            author = "Mary Shelley",
            category = "Literature",
            description = "The gothic origin of science fiction: hubris, humanity, monsters, and responsibility.",
            keywords = listOf("frankenstein", "mary shelley", "monster", "science fiction", "gothic"),
            downloadCount = 85400
        ),
        CuratedBook(
            id = 1232,
            title = "The Prince",
            author = "Niccolò Machiavelli",
            category = "Strategy",
            description = "Realistic handbook on political power, leadership, fortune, and statecraft.",
            keywords = listOf("prince", "machiavelli", "niccolo", "strategy", "power", "politics"),
            downloadCount = 36800
        ),
        CuratedBook(
            id = 4363,
            title = "Beyond Good and Evil",
            author = "Friedrich Nietzsche",
            category = "Philosophy",
            description = "Provocative critique of traditional morality, dogma, and the will to power.",
            keywords = listOf("beyond good and evil", "nietzsche", "friedrich", "philosophy", "morality"),
            downloadCount = 31200
        ),
        CuratedBook(
            id = 174,
            title = "The Picture of Dorian Gray",
            author = "Oscar Wilde",
            category = "Classics",
            description = "Haunting philosophical novel on vanity, aestheticism, hedonism, and moral decay.",
            keywords = listOf("dorian gray", "oscar wilde", "portrait", "hedonism", "aestheticism"),
            downloadCount = 39400
        ),
        CuratedBook(
            id = 11,
            title = "Alice's Adventures in Wonderland",
            author = "Lewis Carroll",
            category = "Literature",
            description = "Classic whimsical tale exploring curiosity, logic, nonsense, and surreal imagination.",
            keywords = listOf("alice", "wonderland", "lewis carroll", "white rabbit", "nonsense"),
            downloadCount = 41200
        ),
        CuratedBook(
            id = 1661,
            title = "The Adventures of Sherlock Holmes",
            author = "Arthur Conan Doyle",
            category = "Mystery",
            description = "Twelve legendary detective stories pioneering deductive reasoning and keen observation.",
            keywords = listOf("sherlock holmes", "conan doyle", "watson", "detective", "deduction"),
            downloadCount = 48500
        ),
        CuratedBook(
            id = 205,
            title = "Walden",
            author = "Henry David Thoreau",
            category = "Philosophy",
            description = "Reflections on simple living in natural surroundings and self-reliance.",
            keywords = listOf("walden", "thoreau", "nature", "simplicity", "solitude"),
            downloadCount = 22100
        ),
        CuratedBook(
            id = 10661,
            title = "Discourses of Epictetus",
            author = "Epictetus",
            category = "Stoicism",
            description = "Core practical Stoic lectures on what is within our control vs what is not.",
            keywords = listOf("epictetus", "discourses", "stoic", "stoicism", "control"),
            downloadCount = 18400
        ),
        CuratedBook(
            id = 5200,
            title = "Metamorphosis",
            author = "Franz Kafka",
            category = "Literature",
            description = "Surreal novella on alienation, duty, modern absurdity, and existential burden.",
            keywords = listOf("metamorphosis", "kafka", "franz kafka", "gregor samsa", "existential"),
            downloadCount = 34500
        ),
        CuratedBook(
            id = 16643,
            title = "Essays",
            author = "Ralph Waldo Emerson",
            category = "Philosophy",
            description = "Inspirational essays on self-reliance, spiritual intuition, and individual character.",
            keywords = listOf("emerson", "self-reliance", "essays", "transcendentalism"),
            downloadCount = 19200
        ),
        CuratedBook(
            id = 1998,
            title = "Thus Spoke Zarathustra",
            author = "Friedrich Nietzsche",
            category = "Philosophy",
            description = "Philosophical novel on the Übermensch, eternal recurrence, and overcoming.",
            keywords = listOf("zarathustra", "nietzsche", "ubermensch", "overman"),
            downloadCount = 28900
        ),
        CuratedBook(
            id = 35,
            title = "The Time Machine",
            author = "H.G. Wells",
            category = "Science Fiction",
            description = "Foundational time-travel novella investigating the distant future and human evolution.",
            keywords = listOf("time machine", "wells", "h g wells", "sci-fi", "science fiction"),
            downloadCount = 24100
        ),
        CuratedBook(
            id = 58585,
            title = "The Prophet",
            author = "Kahlil Gibran",
            category = "Poetry & Wisdom",
            description = "Poetic spiritual meditations on love, marriage, children, giving, and freedom.",
            keywords = listOf("prophet", "gibran", "kahlil gibran", "poetry", "wisdom"),
            downloadCount = 17800
        ),
        CuratedBook(
            id = 98,
            title = "A Tale of Two Cities",
            author = "Charles Dickens",
            category = "Classics",
            description = "Epic novel of resurrection, sacrifice, love, and chaos during the French Revolution.",
            keywords = listOf("tale of two cities", "dickens", "revolution", "paris", "london"),
            downloadCount = 42300
        ),
        CuratedBook(
            id = 1400,
            title = "Great Expectations",
            author = "Charles Dickens",
            category = "Classics",
            description = "Coming-of-age journey of Pip confronting wealth, guilt, social class, and true loyalty.",
            keywords = listOf("great expectations", "dickens", "pip", "miss havisham"),
            downloadCount = 31900
        ),
        CuratedBook(
            id = 120,
            title = "Treasure Island",
            author = "Robert Louis Stevenson",
            category = "Adventure",
            description = "The quintessential adventure tale of pirates, hidden gold, courage, and Long John Silver.",
            keywords = listOf("treasure island", "stevenson", "pirates", "adventure"),
            downloadCount = 26700
        )
    )

    fun search(query: String): List<GutenbergBookItem> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyList()

        return curatedBooks
            .filter { book ->
                book.title.lowercase().contains(q) ||
                book.author.lowercase().contains(q) ||
                book.category.lowercase().contains(q) ||
                book.keywords.any { it.contains(q) || q.contains(it) }
            }
            .map { it.toGutenbergBookItem() }
    }
}
