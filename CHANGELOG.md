# Changelog

<!--
Telegram: end each version's section with a hidden block for the StillCraft chat. Start it with a
line "<!-- tg", then 2-4 short lines in Russian for users (what is new, what is fixed), no markdown,
then close it like any HTML comment. The release notes carry it, and the chat bot posts those lines.
-->

## [1.28.1] - 2026-12-28

### Fixed
- **The buttons on the full-screen map of characters always answer.** The first one works there and back: a magnifier comes closer to the hero, or to the one you picked and everyone they are tied to; when the map is moved or zoomed, the same button brings everyone back into sight. «Arrange anew» with nobody moved says so instead of ignoring the tap.

<!-- tg
На схеме персонажей во весь экран заработали кнопки вверху: лупа приближает главного или выбранного персонажа, повторное нажатие возвращает на экран всех.
Волшебная палочка расставляет сдвинутые портреты заново, а если все на местах, так и говорит.
-->

## [1.28.0] - 2026-12-28

### Added
- **Comics and manga (#150)**: a genre of its own, with a background, a dream, a find and a medal, and a **new familiar** that comes with the first one finished: a spider superhero in a mask and a cape, the forty-second. A genre of your own called «Manga» or «Comics» counts too.
- **Bonds both ways (#165).** One switch, «Mutual», instead of two bonds; an arrow at each end on the map.
- **Bonds of your own (#166, #167)**: any word, with an icon and a colour to choose; they stay in the list for the next characters, and can be renamed or deleted.
- **The map of characters on the whole screen (#172, #161).** Pinch to zoom, tap someone to see only their bonds, and drag the portraits where you like: the map remembers it.
- **A widget with a quote a day (#168)**: from your favourites, or from all of them while none is starred. A tap opens the album.
- **«Turn» for a cover (#171)**, and photos from the camera are no longer laid on their side.

### Changed
- Yarn and toys in the den roll about for a moment when you come in, then lie still (#170).

### Fixed
- Yarn and plush toys no longer cover the familiar (#169).
- Section titles on the book's page of details were black on dark.

<!-- tg
Появился жанр «Комиксы и манга», а с ним сорок второй фамильяр – паук-супергерой в маске и плаще. Он приходит за первый дочитанный комикс.
Схему персонажей можно открыть на весь экран, приближать и расставлять портреты как удобно. Связи бывают взаимными и своими – со значком и цветом.
Новый виджет показывает цитату дня из альбома.
Обложку можно повернуть, а клубки и игрушки в логове больше не катаются без конца и не закрывают питомца.
-->

## [1.27.0] - 2026-12-22

### Added
- **Characters of a whole cycle (#159).** «In every book of the cycle» on a character's card shows them in each volume; the cycle's own page has a list of them, to be filled in one place.
- **Characters carried over from the volume before (#163)**, with the bonds between them: all at once, or only those you pick. The other book stays as it was.
- **Characters by the candle and the record (#162).** Look someone up while you read, or write them down; writing pauses the time.
- **Roles of your own can be renamed and deleted (#164)**, for everyone who has them at once.
- **A filter by author (#156)** on every shelf, with a search when there are many.

### Changed
- **Figurines go to any row (#158).** Drag one from row to row, on the shelf and in the studio. The studio opens on the row you were looking at, so a new figurine no longer lands on the first one; on a crowded row it is made smaller instead of being refused.
- The familiar dreams of what you read last before sleep, not of what the day had most of (#147).

### Fixed
- **Books no longer jump when rearranged (#160).** The new order is saved at once; a row made by hand keeps its start, wall and figurines when its first book is carried off; a cycle moves whole and nothing gets stuck inside it; the shelf stays where it was scrolled.
- The first digits of dates and page counts in the chronicle were cut off by a rounded corner, and quiet text was hard to read over a picture (#135).

<!-- tg
Героя можно сделать общим на весь цикл или перенести из прошлого тома вместе со связями. Персонажи теперь открываются и при свече, а свои роли можно переименовать и удалить.
Фигурки на книжной полке перетаскиваются с ряда на ряд, а книги больше не прыгают при перестановке.
В фильтре полки появились авторы.
Фамильяру снится то, что читали последним перед сном, а в хронике даты и страницы видны целиком.
-->

## [1.26.0] - 2026-12-20

### Added
- **Six new familiars** for what came in the last updates: a chameleon actor, a weaver spider, a bumblebee, a bowerbird, a werewolf pup and a dusk bat, each with its egg, its five forms and its own way to be found.

<details>
<summary>More</summary>

- How the new ones are found: ten characters written down in your books (the chameleon), seven bonds between the characters of one book (the spider), three quotes starred as favourites (the bumblebee), three figurines or pictures of your own on the shelf (the bowerbird), a familiar reborn in another form (the werewolf), five sittings at dusk, from 6 to 10 in the evening (the bat).
- Each loves its own kind of reading for +50% mana: books with characters, books with bonds, books with a favourite quote, books on shelves of your own, books of another form than its own, reading at dusk.
- "Familiars in the den" has a new last step at 41, «The whole bestiary»; the one at 35 is now «A travelling circus».
</details>

<!-- tg
Шесть новых фамильяров: хамелеон-лицедей, паучок-ткач, шмель, шалашник, волчонок-оборотень и летучая мышка.
Их приводят персонажи и связи в книгах, избранные цитаты, фигурки на полке, перерождение фамильяра в другой форме и чтение в сумерках.
-->

## [1.25.3] - 2026-12-19

### Fixed
- Sorting books by rating no longer crashes the app when some books are missing a finish date.
- Familiars blink more naturally, and their glasses stay visible when they close their eyes. (#152)
- Removed extra paws from several drawings of the raccoon and Bayun the cat.

<!-- tg
Исправили вылет при сортировке по оценке, если у части книг не указана дата окончания чтения.
Фамильяры моргают естественнее, а оправа очков остаётся на месте, когда они закрывают глаза.
Убрали лишние лапы у енота и кота Баюна.
-->

## [1.25.2] - 2026-12-17

### Changed
- **Shelf tabs in one line:** the tabs scroll sideways again instead of wrapping onto half the screen, all in one colour; every shelf and «+ Shelf» are in the menu under «Shelf ⌄».

### Fixed
- Your own spine pictures are no longer stretched: the book takes the picture's proportions.

<!-- tg
Полки снова в одну строку, листаются вбок и одного цвета; все полки и «+ Полка» – в меню под стрелкой у «Полка»
Свои картинки корешков больше не растягиваются: книга берёт пропорции картинки
-->

## [1.25.1] - 2026-12-17

### Changed
- **Bonds you can follow:** a tap on someone in the map lights up their bonds; a second tap opens them.
- **A big cast, one at a time:** past twelve characters the map puts one in the middle with everyone bound to them round about; a tap on a neighbour moves to them.

### Fixed
- Two bonds between the same two characters both show, bowing apart. Cast cards in a row are one height.

<!-- tg
Карта персонажей стала понятнее: нажатие на персонажа подсвечивает его связи, а две связи между одной парой больше не сливаются
Если персонажей много, в центре один, вокруг – все, с кем он связан, и по связям можно переходить от героя к герою
-->

## [1.25.0] - 2026-12-17

### Added
- **Shelf studio:** figurines, your own pictures, rows, backgrounds, wood and trims; each tab can have its own look.
- **11 new backgrounds, 3 woods, 8 trims;** long rows swipe sideways.
- **Characters** in a book, **favourite quotes**, **window views** in the den.

### Changed
- Covers in a row are one size; «Familiar picks» is a button by the filters.

<details>
<summary>More</summary>

- **The shelf studio:** the flower above the shelf opens it. Figurines from a catalogue or your own pictures, stood anywhere on a row or between books; rows started from any book, or the books spread over as many rows as you like; wood, trim and background for the whole shelf or for one row; your own styles to save and put back.
- **A look for each tab:** «Reading», «Want», «Cycles» or a shelf of your own can have its own wood, trim and background, or share one look.
- **Backgrounds, wood, trims:** eleven painted backgrounds that run on down the shelf (the seasons, night, sea, rain, damask among them); cherry, driftwood and carved wood; bunting, autumn leaves, pine, dried flowers, stars, lanterns, moss and cranes.
- **Swipe sideways:** a row can be as long as you make it; going back to screen-wide asks before splitting long rows.
- **Characters:** a book's «Characters» tab keeps its cast, with a picture, a part in the story (or your own) and how they stand to each other.
- **Favourite quotes:** mark one, filter by them, or have a line at random.
- **Window views:** four windows for the den, each with dawn, day, dusk and night that follow the clock.
- **The shelf as a card:** share the shelf, its rows and background, as a picture.
- A row of covers is only as tall as its longest caption. Prettier windows for medals, new familiars and other news. The shelf's tabs wrap onto two lines; «Want to read» is «Want» there.
- A sitting can be deleted from a book's chronicle, and its mana goes back. A cycle's name stands on its shelf's board.
- The kitsune's tails follow the genres you finish, nine at most. Characters, bonds and favourites travel with the backup. Database version 15.
</details>

<!-- tg
Мастерская полки: фигурки, свои картинки, ряды, фоны, дерево и гирлянды, у каждой вкладки свой вид
11 новых фонов, 3 породы дерева и 8 гирлянд, длинный ряд листается вбок
В книге – «Персонажи», у цитат – избранное, в логове – окна со сменой времени суток
Обложки в ряду одного размера, «Фамильяр выберет» – кнопка у фильтров
-->

## [1.24.2] - 2026-12-13

### Fixed
- **A book marked finished by mistake can be taken back:** a finished book has «Not finished yet» under «Read again». It asks what page you are on and puts the book back on the reading shelf there; the sitting that finished it no longer counts as a finish, and the familiar gives back the mana for finishing, to get it again when you really do.

<!-- tg
Если случайно отметили книгу дочитанной, это теперь можно отменить: на странице книги есть кнопка «Ещё не дочитана».
Укажите, на какой вы странице, и книга вернётся в «Читаю».
-->

## [1.24.1] - 2026-12-11

### Fixed
- **Sharp familiars on the share cards:** the cards drew the familiar from its coarse 80×80 copy, blown up into blocks, so the new forms lost their detail. They now draw it from the fine copy the screen shows.

<!-- tg
Фамильяр на открытках снова чёткий: рисуется с той же детализацией, что и в приложении, а не крупными квадратами.
-->

## [1.24.0] - 2026-12-11

### Added
- **Forms drawn anew (#132, #126):** each of the 35 familiars is drawn from scratch in each of its five forms – starry, misty, blooming, wise and wild – as a grown-up and as an ancient one. The forms are no longer a tint over the same picture, so the familiar keeps its own colours.
- **Growth past ancient (#131):** after Ancient come Ancient II, III and on, every 4000 mana. With each age one more light in the form's colour burns beside the head.
- **The form follows the books:** a familiar fed for long on books of another kind (the last 1500 or so mana mostly of it) is reborn in the form they lean to, with a word about it.
- **Candle time right by the candle (#113):** a tap on «the candle will burn about … min» opens «How we read» with the times to pick: 15, 20, 30, 45, 60 or 90 minutes.
- **«Listen» under «Light the candle» (#92):** once you have listened to a book, the den offers to start the record straight away.
- **Moving a sitting (#116):** a tap on a sitting in the book's chronicle moves it to another day; its time, pages and mana stay.
- **A book from the library onto your own shelf (#124):** «+» on a shelf of your own offers a new book or one you already have, with a search.

### Changed
- **Your own shelf's menu:** renaming and deleting a shelf of your own moved into «✎ Shelf» beside the order and filters.

### Fixed
- **Asleep with eyes shut (#123):** the lines that say the familiar dozes now show it with its eyes closed.
- **The widget's last line (#129, #130):** on a small widget the pages and today's goal are written short and are no longer cut off.

<!-- tg
Фамильяры перерисованы с нуля: у каждого пять своих форм, и форма теперь меняется, если долго читать книги другого жанра
После Древности рост продолжается: Древность II, III… и с каждой эпохой рядом загорается огонёк цвета формы
Время свечи выбирается прямо у свечи, «Слушать» – сразу из логова, запись в хронике можно перенести на другой день
На свою полку можно поставить книгу из библиотеки, виджет больше не обрезает строку, а дремлющий фамильяр закрывает глаза
-->

## [1.23.0] - 2026-12-08

### Added
- **Take my word for it (#104, #81):** a switch in Settings → Reading: the familiars never sniff at a sitting that looks too quick for its minutes. The sniffing note points to it.
- **The shelf that opens first (#94):** Settings → Look picks it: Reading, Want to read, Read, All or a shelf of your own.
- **The same book twice (#111):** adding a book whose title (and author, if given) is already on the shelves says on which one, with a link to it.

### Changed
- **«+» adds to the shelf it is on (#118):** from Want to read a new book goes to Want to read, from Read to Read, from a shelf of your own onto it too.
- **The draw on the shelves while reading (#108, #105):** «Let the familiar pick» stays on Want to read and your own shelves even with a book open – a short one between the chapters of a long one. The den keeps its own rule.
- **The finish date after a break (#117):** a book put down for more than three days and taken up again is paced from where it was taken up, not over the break.

### Fixed
- **The burrow by day (#119):** «The burrow under the hill» was drawn by day almost as the old attic; now it is the burrow by day too, wooden walls and roots.

<!-- tg
Нора под холмом днём теперь тоже нора, а не старый чердак
Дата «дочитаешь около…» больше не портится из-за перерыва в чтении
В настройках: «Верить на слово» – фамильяры перестают принюхиваться, и выбор полки, которая открывается первой
«+» кладёт книгу на ту полку, где нажали, предупреждает о дубле, а «Пусть выберет фамильяр» есть на полке, даже когда что-то читаете
-->

## [1.22.2] - 2026-12-04

### Fixed
- **«How we read» opens all the way again:** on a low screen (a phone on its side, large text) the sheet stopped halfway and would not scroll, so rain or the fireplace could not be picked. Now it opens whole, scrolls, and stays open when the phone is turned.

<!-- tg
Окно «Как читаем» снова раскрывается целиком и прокручивается: дождь или камин можно выбрать и на невысоком экране, и с телефоном боком.
-->

## [1.22.1] - 2026-12-04

### Fixed
- **The keyboard no longer hides the note to self:** at the bottom of a book's card the keyboard covered it and the page would not scroll down. Now the page makes room, and the note with its Save button stays above the keyboard as it grows.

<!-- tg
Заметку для себя внизу карточки книги больше не закрывает клавиатура: страница поднимается, а заметка и кнопка «Сохранить» остаются видны, пока пишешь.
-->

## [1.22.0] - 2026-12-03

### Added
- **Arrange the den:** drag what stands in the den, and the season's decorations too, wherever you like it (#96). In «Furnish», under «Arrange the den».
- **The bestiary sorts and filters:** all, in the den, eggs, not found yet; those in the den by age or by growth (#103).
- **About the book:** a description in the book's card, from Google Books or in your own words (#100).
- **Pictures in notes:** put a hero, a map or anything else from the gallery with a note (#100). Notes can be made before the first page too.
- **The draw from your own shelves:** the familiar picks from a shelf of yours as well, not only from Want to read (#98).

### Changed
- **The draw starts a cycle at its beginning:** of a cycle only the first volume not yet read can come up (#101).
- **The fir is up all December:** the winter holidays in the den last from 1 December to 14 January (#102).
- The draw stays off the shelves while a book is being read, as in the den.

<details>
<summary>More</summary>

- Where things were moved is kept with the backup's settings, and the den looks the same on share cards, visiting cards and in Lingvale.
- A note's picture travels with the backup, like covers. Database version 14.
- From your own shelf the familiar draws what is still to read or set aside; finished and current books stay out.
</details>

<!-- tg
Вещи в логове теперь можно расставлять пальцем, ёлку тоже: «Обустроить» → «Расставить». А сама ёлка стоит весь декабрь.
В бестиарии появились фильтры и сортировка, у книги — поле «О книге», а к заметке можно приложить картинку.
Жребий фамильяра тянет и со своих полок, а из цикла выбирает первый непрочитанный том.
-->

## [1.21.0] - 2026-11-30

### Added
- **Twelve new familiars:** a will-o'-the-wisp, lovebirds, a ferret detective, a little kraken, a marathon hare, a sloth, a fortune toad, a chronicler mouse, a raccoon, a polyglot myna, a yeti and an ancient tortoise, each found its own way.
- **Books in another language:** mark it in the book's form; the myna loves them (#39).

### Changed
- The nearest medal in the den opens that medal, not the whole list (#90).

### Removed
- Rare colourings and the reading glasses are gone (#88).

<details>
<summary>More</summary>

- How the new ones are found: three fantasy books (the wisp), three romances (the lovebirds), three mysteries (the ferret), three adventures (the kraken), a book of 100 pages or more read in one day (the hare), four weekends in a row (the sloth), a book the lottery picked, read to the end (the toad), five notes on books (the mouse), three books paused or put down (the raccoon), a book in another language (the myna), seven days of reading in December (the yeti), a year with your familiars (the tortoise).
- Each loves its own kind of reading for +50% mana: its genre, 50 pages at a sitting, weekends, lottery books, books with notes, switching books, books in another language, winter, books that waited a year on the shelf.
- "Familiars in the den" has a new last step at 35, «The whole bestiary»; the one at 23 is now «A full ark».
- Familiars that hatched shining look like the others now, and the medal for one is gone; the reading glasses after classics, history and non-fiction are gone too.
- Lingvale can reach Familiar on Android 8 too: asking there made the app crash.
</details>

<!-- tg
Двенадцать новых фамильяров: огонёк, неразлучники, хорёк-сыщик, малыш-кракен, заяц-марафонец, ленивец, жаба-гадалка, мышка-летописец, енот, майна-полиглот, йети и древняя черепаха.
У книги можно отметить «На другом языке», а «Ближайшая медаль» открывает саму медаль.
Редких окрасов и очков больше нет.
-->

## [1.20.2] - 2026-11-29

### Fixed
- **The village from Google Play sees this app:** Lingvale installed from Google Play is signed with Google's key, and the bridge answered only the one from GitHub, so its house stood with "signed differently". Now both are answered.

<!-- tg
Lingvale из Google Play теперь видит это приложение: раньше дом в деревне стоял с пометкой «собран другим ключом».
-->

## [1.20.1] - 2026-11-28

### Fixed
- **A sitting past midnight keeps the streak (#93):** reading from 23:30 to 00:09 now counts for the evening it began on as well as the night it ended in, so the streak no longer breaks.

<!-- tg
Чтение через полночь больше не обрывает серию: сессия с 23:30 до 00:09 засчитывается и вечеру, когда вы начали.
-->

## [1.20.0] - 2026-11-24

### Added
- **Books that read fast:** mark a comic, manga or poems, and the familiar won't doubt your pace (#83).
- **A view for each shelf:** covers, list or spines, kept per tab (#84).

### Changed
- The slime can swallow things of up to 80 letters, not 30 (#82).

### Fixed
- The silk bookmark no longer insists on page 213 (#85).

<details>
<summary>More</summary>

- A book marked «Reads fast: a comic, manga, poems» in the book editor is never sniffed at, and its sittings don't count when the familiar learns your usual pace for other books.
- The view picked on a tab (All, Reading, Want to read, Cycles, your own shelves) stays with that tab; a tab never set shows the shelf as before.
</details>

<!-- tg
Комиксы, мангу и стихи можно отметить «Читается быстро»: фамильяр не будет принюхиваться к темпу.
У каждой полки свой вид: обложки, список или корешки.
Слайму можно скормить вещь до 80 букв.
Шёлковая закладка больше не твердит про 213-ю страницу.
-->

## [1.19.2] - 2026-11-22

### Changed
- **My genres (#77):** one list of all your own genres and subgenres, grouped by the genre they are part of, each with its books, a pencil and a bin. It opens from «My genres» beside «+ Own genre» in the book editor and in the shelf filter. Before, renaming or deleting one was only possible from a shelf filtered to it alone.
- Deleting a genre says how many books are in it and which genre they stay in; the chosen own genre in the book editor can be renamed or deleted right there.

<!-- tg
Свои жанры и поджанры теперь собраны в окне «Мои жанры»: переименовать или удалить можно прямо из редактора книги или фильтра полки
Перед удалением видно, сколько в жанре книг и в каком жанре они останутся
-->

## [1.19.1] - 2026-11-20

### Fixed
- **Dreams after reading past midnight:** reading until 6 am counts, and the dream cloud stays until 6 pm instead of vanishing at noon.
- **The dream album fills on its own:** a dream is kept as soon as its cloud shows, even if you never tap it.

<!-- tg
Сны после чтения за полночь: всё, что прочитано до шести утра, снится фамильяру, а облачко со сном висит до шести вечера, а не пропадает в полдень.
Альбом снов теперь пополняется сам, как только облачко появилось, даже если на него не нажимать.
-->

## [1.19.0] - 2026-11-20

### Added
- **Pause the candle:** a round button by the timer stops it while you're away or writing (#70).
- **Notes while reading,** next to quotes, from the candle and the book's page (#67).
- **Half stars:** tap a star twice for half (#60).
- **A «Reading now» widget:** the book on the go with its cover and the familiar (#61, #68).
- **Log a past day** in the quick log (#71); **add a whole cycle** at once (#37).
- **Weekly guild errands** besides the month's (#42).
- **Shelves by hand:** start a new plank from any book (#65); pick several books and put them on your shelves together (#74).
- **A loud candle bell,** like an alarm: heard face down or on silent (#24).

### Changed
- The candle fits one screen; its settings moved into a sheet. The book page has tabs instead of a long scroll.

### Fixed
- The year in review names the true last book: a date picked without a time no longer lands at noon (#59).

<!-- tg
Свечу можно поставить на паузу, а по ходу чтения – делать заметки рядом с цитатами.
Оценки с половинками звёзд, запись чтения за прошлые дни и весь цикл книг сразу.
Новый виджет «Читаю сейчас», поручения гильдии каждую неделю, свои полки вручную и раскладка нескольких книг разом.
Экран свечи и страница книги стали проще, а сигнал свечи можно сделать громким, как будильник.
-->

## [1.18.0] - 2026-11-18

### Added
- **Lingvale can move Familiar to a new phone:** the village saves the backups of all the -ling apps into one file and loads them back on another phone. It is the same backup the settings make, and Familiar loads it only when you confirm it in Lingvale.

### Fixed
- **The backup carries the den and the settings:** a backup held the books, sittings, familiars, finds and quotes, but not what lives in the settings: the things bought and placed in the den, mana spent, spare candles, your own shelves and genres, the year's goal, earned feats, the look of the shelf. After a restore those started from nothing. Now they travel in the file, with your own backdrop picture. Older backups still load and leave the settings as they are.
- **A big library saves its backup:** with many covers on the phone the backup ran out of memory and nothing was saved. The pictures now go into the file one at a time, and come back the same way.

<!-- tg
Lingvale теперь умеет переносить Familiar на новый телефон: одна копия на все приложения семейства.
В копию теперь попадают логово, свечи, свои полки и жанры, настройки и собственный фон – раньше они не переносились.
Копия большой библиотеки с обложками больше не обрывается из-за нехватки памяти.
-->

## [1.17.1] - 2026-11-17

### Fixed
- **The bestiary's red dot means news again:** it lights when a new egg appears and goes out once you have looked into the bestiary, instead of glowing for as long as any egg waits to be taken in (#64).

<!-- tg
Красная точка на двери бестиария больше не горит постоянно: она появляется, когда приходит новое яйцо, и гаснет, как только вы заглянули в бестиарий.
-->

## [1.17.0] - 2026-11-16

### Added
- **Lingvale, the village of the pets from all our apps:** Familiar now has a small read-only bridge, so in Lingvale you can build the reading room and its residents move in with their days. The bridge answers only Lingvale signed with our key; it changes nothing and nothing leaves the phone.

<!-- tg
Питомцы Familiar теперь могут жить в Lingvale – общей деревне наших приложений.
В Lingvale для них можно построить читальню, и жильцы переедут туда сами вместе со своими днями.
Данные остаются в Familiar: деревня их только читает.
-->

## [1.16.3] - 2026-11-16

### Added
- **Books of any size on the planks:** hold a book to set its own height and thickness, or make every book bigger or smaller, and all of one height, in the planks' settings (#58).

### Fixed
- **The ancient kitsune's tails stay whole:** a fan of tails no longer runs off the picture and gets cut off in the postcard (#57).
- **No more sleepy eyes after a mystery:** the familiar squints now and then instead of all day, which looked like a stripe across its eyes (#62).

<!-- tg
Книги на полке теперь любого размера: удерживайте книгу, чтобы задать ей высоту и толщину, а в настройках полок можно сделать все книги больше, меньше или одной высоты.
Хвосты древней кицунэ больше не обрезаются в открытке.
После детектива фамильяр щурится иногда, а не весь день: «полоска на глазах» пропала.
-->

## [1.16.2] - 2026-11-15

### Fixed
- **The ball of yarn is in sight again:** toys lie in front of the familiars, so a tail no longer hides them.
- **A guest sits closer to your familiar,** no longer on top of the cauldron and the candles; a companion keeps one place, guest or not.

<!-- tg
Клубок и плюшевая игрушка теперь лежат перед фамильярами — хвост их больше не прячет.
Гость садится ближе к вашему фамильяру и не загораживает котёл и свечи.
-->

## [1.16.1] - 2026-11-15

### Fixed
- **A fast reader isn't doubted any more:** the familiar learns your own pace from your last timed sittings with books of the same kind (paper or e-book) and believes it with room to spare, so someone who always reads quickly stops seeing it sniff. An e-reader's screen is often a third of a printed page, so for e-books it now believes up to 8 pages a minute even before it knows you.

<!-- tg
Фамильяр больше не принюхивается с подозрением, если вы просто быстро читаете: он запоминает ваш обычный темп за последние чтения со свечой.
Для электронных книг он сразу верит большей скорости: экран читалки часто втрое меньше книжной страницы.
-->

## [1.16.0] - 2026-11-14

- Nine new familiars: hydra, Bayun cat, snail, salamander, automaton, pixie, raven, sphinx and post owlet
- 197 achievements with medals, each gives your familiar mana
- Quotes: copy lines out of books, keep an album, share a card
- A second familiar can live in the den beside yours
- Your year in books, page by page; a sleep timer for audiobooks
- New furniture, two new dens, weather in the window, new shelf ornaments
- The slime is redrawn; prettier visiting cards

<details>
<summary>In detail</summary>

### Added
- **Nine familiars**, each found by its own habit and fond of its own reading: the hydra (cycles), the Bayun cat (reading a book again), the snail (the phone face down), the salamander (by the fire), the automaton (science fiction), the pixie (poems and short books), the raven (quotes), the sphinx (the classics) and the post owlet (guests). All drawn, with eggs, rare colourings and the five forms.
- **Achievements:** 197 medals in five chapters (reading, habits, the shelf, familiars, the den), bronze to starlight, each with its own name and a little mana. What was already earned is written down quietly on the first launch. The den shows the nearest medal.
- **Quotes:** copy a line out by the candle or from the book's page, with its page; an album of them, as text or as a card to share.
- **A companion:** settle a second familiar beside yours in the den; it hops and sleeps along and picks up a tenth of every feast.
- **Your year in books:** the year as a story to leaf through, on the Tree tab (the year just ended through January).
- **Sleep timer** for listening: the record stops, playback is paused, and only the minutes until then are counted.
- **Reading again:** a finished book can be taken up from its first page.
- **The den:** a fireplace, an aquarium, glowing mushrooms, a cuckoo clock, a map, a dreamcatcher, a moss rug, a jar of fireflies, a ball of yarn, a plush dragon, a wizard's tower and a burrow to move into; rain, snow, leaves and petals in the window by the season.
- **Shelf ornaments** drawn anew, and eight more: a teapot, potions, an owl, a sleeping dragon, a reading lamp, a cactus, a skull with a candle and a terrarium.

### Changed
- The den is laid out anew: the familiar's line is the caption under the room, the nearest little goal sits in the mana card, and six doors of one size lead to the rest.
- The visiting card is a postcard: the familiar at home, the book it recommends and the code as a postage stamp.
- The slime is redrawn, crisp instead of blurred.

### Fixed
- A long cycle name on the shelf of spines no longer runs across the next cycle's plate.
- An ornament can't stand on the shelf twice any more (one seemed impossible to take away); one put elsewhere moves there.

</details>

<!-- tg
Девять новых фамильяров: гидра, кот-баюн, улитка, саламандра, автоматон, пикси, ворон, сфинкс и почтовый совёнок.
197 достижений с медалями, за каждое фамильяр получает ману.
Цитаты из книг: альбом и карточки для сторис. Второй фамильяр может жить в логове рядом.
Итоги года, таймер сна для аудиокниг, новая мебель, два новых логова, погода за окном и новые украшения полки.
-->

## [1.15.2] - 2026-11-13

### Fixed
- **E-book pages are shorter, and the familiar knows it:** a screen of an e-reader holds far less than a printed page, so honest fast reading of an e-book made the familiar sniff with doubt and cut the mana. For a book marked as an e-book it now believes twice the pace: up to 5 pages a minute instead of 2.5.

<!-- tg
Фамильяр больше не принюхивается с подозрением к быстрому чтению электронных книг: страницы в читалке короче, и для книги с пометкой «Электронная» он верит вдвое большей скорости.
-->

## [1.15.1] - 2026-11-13

### Fixed
- **A day you didn't read stays empty in the calendar, for a new book too:** a book set on the Reading shelf and first opened a few days later filled the days in between with its cover, though nothing was read on them. Once you read in the app, only the days you read are marked; books brought over from elsewhere still fill the days before that (#50, #51).
- **A new genre grows a new tail:** the kitsune's tails behind her back hid behind her, so a new genre's tail seemed to recolour an old one; they now rise above her back (#49).
- The label with the familiar's kind and age moved to the top corner of the den, so it no longer covers the familiar or what the slime holds (#35).

<!-- tg
Новая книга больше не закрашивает в календаре дни, когда вы не читали.
Хвост кицунэ за новый жанр теперь виден, а не прячется за спиной.
Надпись с видом фамильяра переехала в верхний угол и больше не закрывает предметы внутри слизня.
-->

## [1.15.0] - 2026-11-12

### Changed
- **Drawn anew, twice as fine:** the familiars and their eggs, the den with every piece of furniture and its seasonal decorations, the tree of stories, the finds in the casket and the dreams are all redrawn, and show with twice the detail of before. Blinking, hats, glows and everything else that moves still works over them.
- **Earned by reading, not by growing up:** the kitsune grows a tail for every genre you finish, in that genre's colour, and no longer gets them just by reaching a new stage (#41). In the same way the dragon keeps the books it has read beside it, the sprout opens a flower for every morning of reading, the chimera sews on a patch for every genre of your own, the magpie keeps a gem in its nest for every subgenre, and the moth gains a star for every night of reading.
- The kitsune only talks of counting and curling up in her tails once she has two or more (#40).

### Added
- **Swipe between shelves:** on the Shelf screen, swipe left or right to go to the next shelf tab (#45).

### Fixed
- **A day you didn't read stays empty in the calendar:** a book read in the app marked every day between its sittings, so a missed day showed its cover; now only the days it was read are marked (#48).
- **A cycle stands in order:** sorted by recent or by date added, the second volume could stand before the first; a cycle's volumes now keep their order under any sort but your own (#47).
- Switching between the hand-drawn and the classic look in the settings now changes the familiars at once, the widget included.

<!-- tg
Фамильяры, яйца, логово, древо, находки и сны перерисованы и стали вдвое детальнее.
Хвосты кицунэ, книги дракона, цветы ростка, заплатки химеры и камушки сороки теперь появляются за прочитанное, а не просто с возрастом.
Полки на экране «Полка» можно листать свайпом, а тома цикла стоят по порядку.
Пропущенный день больше не закрашивается в календаре, а смена вида фамильяров в настройках срабатывает сразу.
-->

## [1.14.0] - 2026-11-10

### Added
- **Shelves like real ones:** in the spines view a cycle's volumes stand together in order with a brass plate under them bearing its name, and each spine shows its volume number (#34).
- **How a book stands:** hold a book to stand it spine out, turn it cover out, or lay it down in a pile, either with its neighbours or in a pile of your choice.
- **Spines in seven styles:** from the cover, cloth, leather, paperback, black and gold, parchment and modern, or upload a photo of the real spine.
- **Drag to rearrange:** hold a book and drag it along the shelf or within a pile; dropped on a book in a pile it joins that pile. The shelf keeps the order as "My order".
- **Decorated planks:** the flower button above the shelf turns on decorating: walnut, ebony, birch or white wood, brass, fairy lights, ivy or lace trim, and a plant, candles, a crystal, an hourglass, a globe, a bookend or your familiar's finds among the books, each one dragged where you want it.
- The same choices for a book are on its page under "On the shelf of spines"; a backup keeps them, uploaded spines included.

<!-- tg
Полки корешками стали как настоящие: тома цикла стоят вместе, под ними табличка с названием, на корешках номера томов.
Удерживайте книгу, чтобы поставить её обложкой вперёд, положить в стопку или сменить корешок: семь стилей или своё фото.
Удерживайте и тяните, чтобы переставить книги, порядок сохранится как «Своя расстановка».
Цветок над полкой включает украшение: дерево, гирлянда, плющ, свечи, растения и находки фамильяра.
-->

## [1.13.3] - 2026-11-09

### Fixed
- **The candle lights again:** a candle left burning for a book that was then deleted kept "Light the candle" from working for every other book: the screen opened and closed at once. Such a candle is now put out, and the candle lights for the book you tap. A sitting left burning also comes back to the front again when the app opens.

<!-- tg
Исправили свечу: если книгу удалили, пока свеча горела, кнопка «Зажечь свечу» больше ни для какой книги не работала. Теперь свеча зажигается.
Незаконченное чтение снова открывается само, когда вы возвращаетесь в приложение.
-->

## [1.13.2] - 2026-11-09

### Fixed
- **The calendar paints only days of reading:** a book still being read filled every day from its start to today, so a day with nothing logged showed every book on the "Reading" shelf, and a book shelved but never opened painted days it wasn't read. Now an open book fills its days only up to its last sitting, and one never opened fills none; finished books still fill from start to finish (#30).

<!-- tg
Исправили календарь: в день, когда вы не читали, больше не появляются все книги из «Читаю».
Книга, которую добавили в «Читаю», но ещё не открывали, не закрашивает дни.
Прочитанные и перенесённые книги по-прежнему закрашивают все дни от начала до конца.
-->

## [1.13.1] - 2026-11-08

### Added
- Support Familiar: Settings → StillCraft has a fifth line, «Поддержать Фамильяра · на свечи и угощения для фамильяров», which opens the StillCraft support page in the browser.

<!-- tg
В настройках, в блоке StillCraft, появилась строчка «Поддержать Фамильяра» – на свечи и угощения для фамильяров.
-->

## [1.13.0] - 2026-11-08
- **When you began a book:** a book's page shows the day it was started, and "Edit" sets any day; a book added as already read takes its start day too (#30).
- **The calendar fills a book's days:** a day with nothing logged shows the books open then, from the day each was started to the day it was finished, so books brought over from another app paint their weeks as well (#30).
- **Two books on one day share the cell:** two covers side by side, and "+N" when there were more.
<!-- tg
Дату начала книги теперь можно поменять, как и дату окончания.
Календарь закрашивает все дни от начала книги до конца – и перенесённые книги видны целиком.
Если в один день читалось две книги, клетка делится пополам.
-->

## [1.12.2] - 2026-11-08
- **Buttons fit:** "Light the candle" and "Log" share the row by their words and go one under the other when both don't fit, so neither is cut short on a narrow screen or with large text (#31). In Russian the fed meter is called simply «Сытость», so it isn't cut either.
<!-- tg
Кнопки «Зажечь свечу» и «Отметить» больше не обрезаются: если не помещаются рядом, встают одна под другой.
-->

## [1.12.1] - 2026-11-08
- **A percent stays what you typed:** 52% on an e-book or an audiobook no longer comes back as 51% after the sitting (#29).
<!-- tg
Исправлено: прогресс в процентах больше не уменьшается на единицу – введённые 52% так и остаются 52%.
-->

## [1.12.0] - 2026-11-07
- **The classic familiars, if you miss them:** Settings → Look → Familiars → "Classic" brings back the familiars as they were before 1.10, drawn in code, with their seasonal hats and form crowns (#27). "Hand-drawn" stays the default.
<!-- tg
Вернули классических фамильяров — тех, что были до перерисовки, со шляпами и коронами.
Включаются в Настройки → Вид → Фамильяры → «Классические».
-->

## [1.11.0] - 2026-11-06

- **A one-cell widget:** "Familiar · small" shows just the familiar you read with, with a thin line of how fed it is today (#23). Both widgets now show its grown form and rare colouring too.
- **The candle for as long as you like:** Settings → Reading → "Other…" takes any length from 1 to 600 minutes (#25).

<!-- tg
Новый маленький виджет 1×1 — только твой фамильяр и тонкая полоска сытости.
Свечу теперь можно поставить на любое время: Настройки → Чтение → «Своё…».
-->

## [1.10.0] - 2026-11-06

- **Hand-drawn familiars:** all fourteen are redrawn as cute chibi pixel art, with big glossy eyes and pink cheeks, at every stage from hatchling to ancient. They still breathe, blink, fall asleep, squint with pleasure when stroked, float and turn to stone; the slime still shows what it swallowed, the moth gains stars and the ghost its wisps.
- **Forms and the rare colouring, recoloured:** each form has its own shade (starry indigo, dusky violet, rose, old gold, leaf green) and each familiar its own rare palette; the eyes, cheeks and mouth stay as drawn.
- **No more hats:** the seasonal hats and the form crowns are gone; the bloom wreath and the astral moon stay.
- **Postcards** show the familiar with its eyes open. The wisps and sparks circling a familiar pass in front of it as well as behind.
- **A new app icon** with the new kitsune.

<!-- tg
Фамильяры перерисованы: все четырнадцать теперь милые, с большими блестящими глазами — на каждой стадии.
Формы и редкий окрас получили свои красивые цвета, сезонные шляпы убраны.
На открытках фамильяр с открытыми глазами, и у приложения новая иконка.
-->

## [1.9.1] - 2026-11-03

- **Settings in three tabs:** Reading (name, daily goal, the ritual, the reminder), Look (theme, background, language) and Data (backup, books from another app, community, about). The backgrounds are a grid, all in sight.

<!-- tg
Настройки разложены по вкладкам: «Чтение», «Вид» и «Данные» — без длинной простыни. Фоны теперь видны сеткой.
-->

## [1.9.0] - 2026-11-03

- **A background picture:** behind every screen, softened so the text stays clear. A public-domain photo for each genre (Openverse, CC0; credits in `assets/backdrops/CREDITS.txt`), the genre of the book being read, or a picture of your own from the gallery. Settings → Background.
- **The day, when a book is finished:** logging a sitting with "Book finished" shows the day it was finished, and it can be set to another day.

<!-- tg
Новое: фон приложения — красивые фото по жанрам, «по книге» или своя картинка из галереи (Настройки → Фон).
Когда отмечаешь книгу дочитанной, можно сразу выбрать дату прочтения.
-->

## [1.8.0] - 2026-11-03

- **One subgenre in several genres:** "Mysticism" can sit both in horror and in mystery; a name is taken only within its own genre (#15).
- **The day a book was finished can be moved:** on a finished or abandoned book, tap Edit beside the date. Imported books that came dated the day of the import (Yandex Books shows nobody the dates) can get their real month and year back (#19).
- **A year goal of your own:** any number of books, not only the ones offered (#17).
- **Paper or e-book:** a book is on paper, an e-book or an audiobook, and the shelf filters by each. Books from Yandex Books and Bookmory come as e-books when they are (#20).
- **Russian lines fit any name:** "Призрак готово…" and two other lines no longer give the familiar a grammatical gender (#21).
- **A bell for the candle:** when the ritual candle burns out, a chime and a buzz, or a notification when the app isn't in front; it can be turned off in Settings (#22).

<!-- tg
Один и тот же поджанр теперь можно добавить к разным жанрам: «мистика» и у ужасов, и у детективов.
Дату прочтения можно поменять в карточке книги — для книг из импорта, которые получили сегодняшнюю дату.
Цель на год — любое своё число; у книги появился формат «бумажная / электронная / аудио».
Когда свеча догорает, звучит сигнал и вибрация, чтобы не зачитаться (выключается в настройках).
-->

## [1.7.0] - 2026-11-01

- **The shelf as spines:** besides covers and a list, the shelf can stand as spines on wooden planks. Thick books are thick, each keeps its own height, the spine takes the colours of its cover (or its genre's, with gold bands), the title runs down it, a book being read has its ribbon sticking out and an abandoned one fades. Cycles stand on planks of their own, volumes in order.
- **The month in covers:** a calendar where each day shows the book finished that day (with a star) or the one read most; go back month by month and tap a cover to open its book. Beside it, the year in covers: a row of finished books for every month.
- **Books finished, in numbers:** the ledger now counts this year's books or all of them: how many, pages, the average length, stars and days a book, authors; month by month or year by year; genres, your stars, how long the books were, and the authors you come back to.
- **The tree in three pages:** Overview (the tree, the goal, the saga and the guild), Calendar and the ledger, a tap away at the top instead of at the bottom of a long page.
- **A clearer den:** mana and today's feeding sit right under the familiar; with several books open, pick the one the candle is for; the den, the casket, the bestiary and visits are one row of tiles.
- **The next volume:** a cycle shows which book comes next.

<!-- tg
Полку можно показать корешками на деревянных полках: толщина по страницам, цвет от обложки, у читаемой — закладка.
Новый календарь: каждый день с обложкой книги, которую ты читал или дочитал, и год в обложках по месяцам.
Счётная книга считает дочитанное за год или за всё время: жанры, оценки, длину книг, любимых авторов.
Древо и логово стали удобнее: вкладки «Обзор / Календарь / Счётная книга», мана и сытость сразу под фамильяром.
-->

## [1.6.0] - 2026-11-01

- **Import from Yandex Books:** `tools/yandex_books.js` (paste it in the browser console on a profile page) or `tools/yandex_books.py` saves a reader's books as a CSV Familiar imports: finished, reading and wanted, with covers, genres, audiobooks and comics.
- **Import from Livelib Backup:** its CSV, JSON and Goodreads files are read as they are; the shelf comes from the file's name.
- **Import from Bookmory:** its backup file (.bookmory) is read as it is: shelves, dates, ratings, pages, covers, audiobooks and your collections as shelves.
- **A book you read before:** a new book can go straight to Read, with the day you finished it and your stars. It counts on the tree and in the stats; your familiar still eats only what you read here.
- **Every cycle when adding a book:** the cycles that match what you type, and "All cycles" when there are more than six.
- **Not going to finish it:** a book can be put down for good, with a few words on why. It goes to the new Abandoned shelf, a quiet graveyard of faded covers with their epitaphs, and can always have another chance. Finished and abandoned books keep a note of your own. "Didn't finish" from Livelib Backup and Bookmory lands there too.
- **Shelves by cycle:** the filter can show one cycle, its volumes in order, and the shelf can be sorted by cycle.
- **A clearer shelf:** shelves are tabs with how many books each holds, the order and the filter are small buttons beside the count, and covers show the author, the percent read and a mark for audiobooks. The filter sheet no longer jumps when dragged.
- **Hold + or −** where you stopped to go by ten minutes or ten pages at a time.
- The import is now Settings → Books from another app, and takes JSON too.

<!-- tg
Импорт из Яндекс Книг, Livelib Backup и Bookmory: полки переедут вместе с датами, оценками и обложками.
Кнопка «Не буду дочитывать»: книга уходит на полку «Брошено» с парой слов о том, почему.
Уже прочитанную книгу можно добавить сразу с датой и оценкой, а полку — отфильтровать по циклу, тома встанут по порядку.
Полка стала понятнее: вкладки с числом книг, автор и процент на обложках; удержание плюса листает по десять.
-->

## [1.5.0] - 2026-10-31

- **Share cards:** pictures of your reading for stories and posts, in a candlelit night or warm parchment, 9:16 or 4:5. The book you're on (its real cover, progress and the day you'll finish it), or every book on the go at once; your month (books, pages, hours, the covers you finished and a square for every day); your year (the numbers, the goal, six months in columns, your favourite genre and pace); and the den. Each card carries a code that opens Familiar on Google Play. Share them from the den, a book, the feast after a sitting, the tree, the ledger and the saga, or save them to the gallery.
- **Import from LiveLib or Goodreads** (Settings → Books from LiveLib or Goodreads): shelves, dates, ratings, pages, genres and cycles; covers are found for a Goodreads export and keep loading after the app is closed. A LiveLib export script is on the website.
- **The tree, this year or all:** the tree can show this year's books or every book you have finished.
- **A clearer den:** the book you're reading and the candle sit right under the familiar, the streak shows beside its name, and notices are slim strips you can close.
- **A lighter guild:** a reward waiting is a small button beside its errand.

<!-- tg
Новое: красивые карточки для сторис и постов — что ты читаешь, твой месяц и год в книгах, с обложками и статистикой.
Импорт книг из LiveLib и Goodreads: полки, оценки, даты и циклы переедут сами, к Goodreads подберутся обложки.
Древо может показывать книги за этот год или все прочитанные.
Логово стало проще: книга и свеча сразу под фамильяром, серия дней — рядом с его именем.
-->

## [1.4.1] - 2026-10-30

- **Fix:** covers come back with a backup. The file now carries the pictures themselves, so covers picked from the gallery survive a reinstall or a move to another phone. Backups saved before this keep only the addresses: covers from the catalogues download again, gallery ones can't be recovered from them.
- **Smoother pixels:** familiars sway, flap and float in twice as many steps, breathe in a slow rise and fall instead of a one-pixel jump, and hop smoothly when tapped in the den. Bats circle and beat their wings, the mandrake's leaves sway, the banner stirs and the cauldron's bubbles rise and wobble. Mana sparks and the tree's fireflies drift without stepping from pixel to pixel.

<!-- tg
Исправлено: обложки теперь восстанавливаются из бэкапа — картинки сохраняются прямо в файле, и обложки из галереи переживут переустановку и переезд на другой телефон.
Анимация стала плавнее: фамильяры мягко дышат и покачиваются, летучие мыши кружат, мандрагора качает листьями, пузыри в котле поднимаются.
-->

## [1.4.0] - 2026-10-28

- **The ledger:** a new page under the saga with the plain numbers: pages a day, minutes a sitting, hours by the candle; your pace in pages an hour, overall and in each genre; when you read most (morning, day, evening or night) and your best day of the week; the last six months as columns, with the books finished in each and how this month compares with the last.
- **When you'll finish:** a book you're reading shows the day you'll finish it if you go on as in the last two weeks.

<!-- tg
Новое: «Счётная книга» под сагой — скорость чтения по жанрам, когда ты читаешь чаще всего и полгода по месяцам.
На странице книги теперь видно, когда ты её дочитаешь, если читать в том же темпе.
-->

## [1.3.4] - 2026-10-25

### Added
- Community links in settings: report a bug, suggest an idea or follow updates through the StillCraft bot on Telegram, and the StillCraft chat.

<!-- tg skip -->

## [1.3.3] - 2026-10-24

- **Fix:** turning “finished the book” off again takes you back to the page you were on, not one page before the end.
- **Fix:** a percent above 100 is kept at 100.

## [1.3.2] - 2026-10-24

- **Progress in percent:** when you log a sitting or add a book, type how far you are in percent instead of the page or minute, as e-readers and audiobook apps show it. The shelf shows the percent next to the page.
- **Audiobooks in hours and minutes:** the length and where you are are typed as hours and minutes, the way shops and players show them.
- **The tree of stories:** the fireflies drift smoothly and blink each at its own pace, with a soft glow instead of a dark outline; more of them come as the tree bears fruit. The crown is even on both sides, and the fruits glow steadily.
- **Fix:** the “finished the book” switch could not be turned off again once tapped while logging a sitting.

## [1.3.1] - 2026-10-23

- **Search finds genres:** typing a genre (“mystery”, “детектив”) in the shelf search finds its books, not only your own genres and subgenres.

## [1.3.0] - 2026-10-23

- **Your own genres and subgenres:** add a subgenre to any genre (Fantasy · Dark fantasy) or a genre of your own (Manga) right in the book editor. The built-in genre still sets the mood, tails, forms and finds; your own colours the cover and sorts the shelf. Rename, move or delete them from the shelf filter.
- **Two more familiars:** the chimera, a patch on its coat for every genre of your own you finish a book in, and the magpie, a shiny thing in its nest for every subgenre, who loves staying in one genre. Fourteen in all.
- **The shelf:** an All view, search by title, author, cycle, genre or shelf, a filter by genre, subgenre, paper or audio and stars, sorting by recent, date added, title, author (by surname), rating, progress or length (tap again to reverse), and a list view with author, genre and progress. The order and the view are remembered.
- Shelves and genres that only books remember (after restoring a backup) show up again.
- The update keeps everything: books, sittings and familiars move to the new database as they are.

## [1.2.0] - 2026-10-20

- **Four more familiars:** the tanuki (loves audiobooks, grows big headphones), the sprout (a flower for every morning of reading), the ghost (a wisp for every horror or mystery, a lantern, a top hat when ancient) and the bookworm (a segment in a finished book's colour at every stage). Twelve in all.
- **Forms:** a grown familiar takes one of five forms for good, after the books it was fed on: astral, shadow, bloom, sage or wild, each with its own colours and crown. The bestiary shows which way it leans. Familiars already grown take theirs on the first start.
- **Character:** every new egg hatches sleepy, gluttonous, curious, grumpy, playful or brave, and it shows in what it says and does.
- **Finds and the casket:** after a sitting the familiar sometimes brings back a little thing from the story, one of 25, some only from one genre or one season.
- **Dreams:** in the morning after an evening of reading, a bubble shows what the familiar dreamt; dreams fill an album.
- **The familiar's draw:** a book drawn from Want to read, with a prophecy.
- **Only N more pages:** the nearest goal under the den, and live in the ritual.
- **Guardian candles:** bought with sparks, they burn by themselves on a quiet day and keep the streak (and the stone) away.
- **Seasons:** Samhain, the winter holidays, Valentine's days, World Book Day and midsummer dress up the den and the familiar, each with its own find.
- **Visits by QR:** a familiar visits a friend's den for a day, with a book to recommend and a gift. Scan with the camera or read the code from a picture.
- **Postcard:** a picture of the familiar in its den with the book and the streak, to share.
- **Search finds Russian books:** Fantlab first for anything typed in Cyrillic (Russian titles, translations, covers and page counts), Open Library for the rest. Google Books, often over its free quota, is the last resort.
- The update keeps everything: books, sittings and familiars move to the new database as they are.

## [1.1.1] - 2026-10-19

- **Fixed: 1.1.0 didn't start after updating from 1.0.0.** The database changed without a new version. Updating now starts with a fresh database and a new egg; the books, sittings and familiars from 1.0.0 are not carried over.
- A book with no page count shows an empty field in the editor instead of 0, so it can be saved.
- The first book in onboarding can get its own cover from the gallery.

## [1.1.0] - 2026-10-19

- **Read or listen.** Any book can be switched between reading and its audio version, sitting by sitting: a gramophone turns instead of the candle, the minutes count by themselves, and the page in the text is optional. Listened sittings are marked with 🎧 in the book's chronicle.
- **Log reading** without the app by the page you reached, or just by minutes of reading or listening.
- **Minutes count like pages:** they feed the daily fill, the streak, nights, guild errands and the heatmap, so a day of listening keeps the chain.
- **Pages are optional:** a book's length can be left out, and a ritual can end without a page; the familiar then eats the minutes.
- **Your own shelves**, with books on as many as you like; rename or delete them any time.
- **Your own cover** from the gallery.
- The first book in onboarding gets its own author field.
- The yarn game is gone; stroking the familiar is sideways only, so the page scrolls over the den.
- A just-made shelf opens at once; a listening ritual has its own wording.

## [1.0.0] - 2026-10-17

The first release of Familiar: a reading tracker with a pixel-art familiar that feeds on stories.

- **Eight familiars** in rich pixel art painted on the phone: the mimic, kitsune and slime (the three you can hatch first), and the dragon, phoenix, griffin, owlbear and moon moth (found by reading). Five stages from egg to ancient, each familiar with its own favourite kind of reading. About one egg in sixteen hatches shining, in a rare colouring.
- **They show what you read:** the kitsune grows a tail for every genre, the dragon sits on a hoard of finished books, the moth's wings fill with a star for every night, the slime keeps what you named inside. Moods follow the last genre read.
- **The spell of forgetting:** two quiet days and the familiar starts turning to stone from the paws up; the phoenix burns to ash instead. A few pages break the spell.
- **The den:** a pixel room furnished with sparks (one for every mana ever eaten), sixteen pieces from a moonlit window to a bubbling cauldron. Stroke the familiar to make it purr, toss it yarn once a day; it sleeps after midnight.
- **The ritual:** a candle that burns while you read, a page counter with a rustle or the page at the end, a synthesised fireplace or rain, and a stillness bonus while the phone lies face down. Audiobooks count minutes with a gramophone. Or log pages read elsewhere.
- **Find a book** in Open Library (Google Books as a fallback): title, author, pages and the real cover, kept on the phone. Or a cover drawn in the genre's colour.
- **Cycles** of books with a reward for reading them all, the tree of stories, a goal for the year with pace, three monthly guild errands and the saga of your year with a square for every day.
- An evening reminder told by the familiar, a home-screen widget, JSON backup, English and Russian, parchment and candlelight themes.
