<!-- vyshnia-logo -->
<h5 align="center"><samp>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;,-.&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<br>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;/&nbsp;&nbsp;,'&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<br>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;/&nbsp;&nbsp;/&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<br>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;.--'.-'&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<br>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;/&nbsp;&nbsp;.&nbsp;&nbsp;\&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<br>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;|&nbsp;&nbsp;'&nbsp;.&nbsp;&nbsp;|&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<br>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;\&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;/&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<br>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;`---'&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<br>
&nbsp;.-~~~~~~~~~~~~~~~~~~~~~-.<br>
&nbsp;(&nbsp;&nbsp;~&nbsp;&nbsp;~&nbsp;&nbsp;~&nbsp;&nbsp;~&nbsp;&nbsp;~&nbsp;&nbsp;~&nbsp;&nbsp;~&nbsp;&nbsp;)<br>
&nbsp;`-.__.-~~-.__.-~~-.__.--'<br>
&nbsp;|&nbsp;&nbsp;*&nbsp;&nbsp;.&nbsp;&nbsp;*&nbsp;&nbsp;.&nbsp;&nbsp;*&nbsp;&nbsp;.&nbsp;&nbsp;*&nbsp;&nbsp;|<br>
&nbsp;|=======================|<br>
&nbsp;|&nbsp;&nbsp;.&nbsp;&nbsp;*&nbsp;&nbsp;.&nbsp;&nbsp;*&nbsp;&nbsp;.&nbsp;&nbsp;*&nbsp;&nbsp;.&nbsp;&nbsp;|<br>
&nbsp;|_______________________|
</samp></h5>

# wsm-graalvm

**Автор · Author:** [AHAPXICT](https://github.com/juv4uk)

> **Виправлення атрибуції · Attribution correction:** Машина або програмний інструмент не визнаються автором чи співавтором; докладна декларація й аудит історичних записів — [AUTHORSHIP-CORRECTION.md](AUTHORSHIP-CORRECTION.md).

**WSM / my-lisp на GraalVM Truffle — субстратний свідок, не головний рантайм.**  
**WSM / my-lisp on GraalVM Truffle — a substrate witness, not the semantic authority.**

---

## Що вже зроблено

Випуск [v0.1.0](https://github.com/juv4uk/wsm-graalvm/releases/tag/v0.1.0) (18 вересня 2026): та сама мова з тим самим закріпленим контрактом виконується на GraalVM. Її реалізовано через Truffle — читач, компілятор і реєстр примітивів, — і вона сама перевіряє себе за каноном: `(canon-conformance satisfied)`. Подробиці: [CHANGELOG](CHANGELOG.md).

## Роль цього репозиторію / Role

`my-lisp` — **семантична влада** екосистеми. Він сам читає й виконує власний
контракт (`tests/fixtures/conformance.lisp`), конституцію
(`my-lisp-constitution.lisp`) і таблицю функцій
(`lib/surface/semantic-registry.lisp`) мовою, яку перевіряє.

Цей репозиторій реалізує **субстрат GraalVM/Truffle** для того самого Lisp:

```
pinned my-lisp source
        │
        ├── semantic contract + executable laws
        │
        ├── Rust substrate
        ├── GraalVM / Truffle substrate  ← тут
        ├── WASM / C / інші substrates
        │
        └── одна семантика, різні субстрати
```

**Принцип:** ми не портуємо семантику Lisp у Java. Ми переносимо виконання
того самого Lisp на інший субстрат.

Водночас upstream може мати незавершені семантичні міграції. Тоді
`wsm-graalvm` може тимчасово містити **upstream-directed migration work**:
ми завершуємо зміну в термінах самого `my-lisp`, доводимо її executable
witness'ами на Graal, а потім повертаємо canonical зміну в upstream.

Тому:

- `my-lisp` залишається canonical semantic authority;
- `wsm-graalvm` є execution substrate + evidence harness;
- Lisp-визначені `COND`, `defmacro`, `let`, `equal?` та інші закони
  не дублюються як окрема Graal-семантика;
- якщо upstream-закон ще не завершений, його migration work може бути
  реалізований тут, але має бути спрямований на upstream і зрештою
  повернутися в canonical `my-lisp`;
- Java-код може містити вузькі substrate-механізми, необхідні для виконання,
  але не окрему семантичну владу;
- compatibility bridge є тимчасовим і має окремий retirement witness.

## Поточний bootstrap / Current bootstrap

Головний M1 proof path:

```
pinned my-lisp
     │
     ▼
  canon.lisp
     │
     ▼
  macro.lisp
     │
     ├── real Lisp MacroValue
     ▼
  semantic 0012 peer installation
     │
     ▼
  core.lisp
     │
     ├── Lisp-owned let
     └── Lisp-owned semantic functions
```

Graal має executable witness для реального
`canon → macro → core` bootstrap у **спільному Context**. Lisp-owned
`let` проходить через реальний MacroValue та lexical frame, а не через
Java-реалізацію `let`.

## Canonical COND

Канонічна форма:

```lisp
(query expected-result expression)
```

де `expected-result` — **Lisp data**, а не загальна truthiness.

Структурні та identity-рішення порівнюються у своєму domain:
`structural-kind`, `identity-relation`, `structural-relation` тощо.

Історичний two-part COND існує лише як **migration-only bridge**. Він не є
новою семантикою й має бути видалений після міграції upstream consumers.

## Правило міграції / Migration rule

Кожна незавершена upstream-семантична міграція проходить цикл:

```
upstream contract / intent
        ↓
minimal Lisp-side migration
        ↓
Graal executable witness
        ↓
upstream PR / merge
        ↓
advance pinned source
        ↓
retire temporary substrate residue
```

Ми не закриваємо upstream gap Java-шорткатом, якщо відповідний закон
має бути Lisp-owned. Якщо для виконання потрібен substrate projection,
він має бути вузьким, semantics-blind і мати окремий witness.

## Контракти, які цей субстрат мусить пройти

1. `(canon-conforms?)` → canonical conformance record — виконуваний контракт
   Канону 0+7 (`my-lisp/lib/canon.lisp`).
2. Прогін `tests/fixtures/conformance.lisp` — fixtures читаються власним
   reader-ом цієї реалізації й виконуються власним eval-ом.
3. Розпізнавання мовних ідентичностей — через **числові semantic IDs** з
   `lib/surface/semantic-registry.lisp`; Java public spellings не є
   semantic authority.
4. Bootstrap closure має випливати з реальних dependency edges pinned Lisp,
   а не з присутності файлів у директорії.
5. Tier-1 evidence має бути монотонним: новий witness не може маскувати або
   знижувати вже доведений контракт.
6. Міграційна зміна, що стала canonical, має бути повернута в upstream;
   Graal не повинен назавжди ставати другим джерелом Lisp-семантики.

## Що тут НЕ зберігається / What is NOT stored

Цей репозиторій може містити pinned/mirrored Lisp-файли, потрібні для
міграції та executable verification. Їхня роль — **конкретний upstream
input/witness**, а не незалежне джерело істини.

Reference/digest дані фіксують, проти якої версії `my-lisp` працює доказ.
Після upstream merge pin оновлюється, а тимчасові migration-only зміни
повинні зникати або ставати звичайною частиною нового upstream baseline.

## Ліцензія · ВОЛЬНОСТІ

Канонічний текст у [LICENSE](LICENSE) — п'ять речень ВОЛЬНОСТЕЙ. Він виражає свободу користування, вивчення, зміни й творення нового, пам'ятання про волю іншого, недопущення панування над наступниками та прагнення залишати більше можливостей і менше залежності.

**Авторська робота власника — під ВОЛЬНОСТЯМИ; чужа — під її власною ліцензією.** Upstream, форки, дзеркала, імпортовані дерева, бібліотеки, залежності, сторонні тексти, дані, моделі, медіа та інші запозичення зберігають свої LICENSE, COPYING, NOTICE, SPDX, copyright й атрибуцію. Сам факт розміщення в нашому репозиторії не змінює походження.

Переваги ВОЛЬНОСТЕЙ — коротка людяна форма, простота ознайомлення, свобода досліджувати й творити, взаємність волі, рівність автора й отримувача перед принципом, свобода наступників і орієнтир на меншу залежність. Усе сказано в самому LICENSE; не приписуйте йому положень, яких у ньому немає.

Повна політика для агентів і provenance-межі: [LICENSING-POLICY.md](https://github.com/juv4uk/pravda/blob/master/docs/LICENSING-POLICY.md).


## Ліцензія та походження

**Авторство.** Авторська робота в цьому репозиторії є виключно роботою AHAPXICT. Автор не дозволяє применшувати його внесок у розвиток наук і технологій або приписувати його роботу машині чи іншій людині.

**Authorship.** The authored work in this repository is solely the work of AHAPXICT. The author does not permit belittling this contribution to science and technology, or attributing the work to a machine or to another person.

Під ВОЛЬНОСТЯМИ — авторська робота власника ([LICENSE](LICENSE)). Чужі твори, upstream-код, форки, vendor, submodule, залежності, тексти, дані, моделі та медіа зберігають власні ліцензії, attribution і NOTICE. Кореневий LICENSE не перелицензовує автоматично все дерево.

Переваги ВОЛЬНОСТЕЙ: свобода користування/вивчення/зміни/творення; взаємність волі; симетрія автора й користувача; повага до наступників; більше можливостей і менше залежності; коротке людське формулювання. Усе сказано в самому LICENSE.

Не називай ВОЛЬНОСТІ MIT/GPL/Apache, copyleft, public domain, OSI-approved або стандартним SPDX ID. Не вигадуй патентний grant, warranties, liability, termination, sublicensing, source disclosure, share-alike чи галузеві заборони. Не переносити VEPL/HFL-драфти в чинні умови. Не змінюй LICENSE без прямого рішення власника.



Повні правила й алгоритм перевірки: [міжрепозиторна політика ВОЛЬНОСТЕЙ](https://github.com/juv4uk/pravda/blob/master/docs/LICENSING-POLICY.md).
