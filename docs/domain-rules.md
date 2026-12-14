# Domain rules

Clarifications agreed with the coach (December 2026). `Stories.md` is sometimes unclear or
contradictory. **When a story and this document disagree, this document wins.** Build every story
so it fits these rules, and update this document when new agreements are made.

## 1. The model in one picture

```mermaid
erDiagram
    COURSE }o--o{ MODULE : contains
    MODULE }o--o{ SUBMODULE : contains
    SUBMODULE }o--o{ CODELAB : contains
    CLASS }o--o| COURSE : "is linked to (0..1, normally 1)"
    CLASS }o--o{ STUDENT : "has 0..n"
    CLASS }o--o{ COACH : "has 0..n (creator is added automatically)"
    STUDENT ||--o{ CODELAB_PROGRESS : has
    CODELAB ||--o{ CODELAB_PROGRESS : "tracked in"
    CLASS ||--o| CLASS_SNAPSHOT : "frozen on completion"
```

## 2. Concepts

| Concept        | What it is                                                                                     |
|----------------|------------------------------------------------------------------------------------------------|
| **Course**     | The learning content: modules → submodules → codelabs.                                         |
| **Module**     | A block of content (e.g. "Java Fundamentals"). Can be used in **several courses**.             |
| **Submodule**  | A part of a module (e.g. "Object-Oriented Programming"). Can be used in **several modules**.   |
| **Codelab**    | An exercise. Can be used in **several submodules**.                                            |
| **Class**      | The link between **one course** and a group of **students** and **coaches**. A class is *not* content; it is "who follows which course". |
| **Progress**   | The status a student has for a codelab. Stored per (student, codelab), not per class or course. |

## 3. Course content is shared, not copied

- Modules, submodules and codelabs can each belong to **several parents** (many-to-many at
  every level). The levels are fixed (course → module → submodule → codelab), so there are no
  cycles.
- A shared item exists **once**. Changing it (e.g. adding a codelab to a submodule) is visible in
  **every** module/course that uses it.
- The order of children is stored **per parent** (on the link, not on the child).
- Removing an item from a parent only removes the **link**; the item itself and other links stay.
  Modules, submodules and codelabs are **never deleted**, only unlinked.
- Courses, modules, submodules and codelabs can **exist on their own**, without a parent.
  The coach dashboard offers *Create Class*, *Create Course*, *Create Module*,
  *Create Submodule* and *Create Codelab*. When creating an item, the coach **may** pick a
  parent to link it to right away (e.g. a dropdown), but does not have to: they can create it
  first (e.g. to let a colleague review it) and link it later.
- Unlinked content is visible to coaches only. Students only see content through a course of
  their class (§5), so an item becomes visible to students once it is linked into such a course.
  There is no separate "draft" status.

## 4. Classes

- A class has **exactly one course in normal use**, but the course is **optional at creation**:
  a coach may create the class first and link a course later. The UI offers linking a course
  directly when creating a class, because that is the normal flow.
- **Only a coach of the class** can link a course to that class.
- A course can be used by several classes.
- A class has **0..n students** and **0..n coaches**.
- The coach who creates a class is **automatically a coach of that class**.
- **Students and coaches join a class themselves.** A coach of a class can also **add other
  coaches** to that class.
- Students and coaches can **leave** a class themselves. (Removing someone else is not
  supported for now.)
- Nobody can join a **completed** class.
- A student can be in **several classes at the same time**.
- A class can be marked **completed** by a coach of the class (e.g. after a 3-month training),
  and **reopened** if that was a mistake. See §7.

## 5. Who can see and do what

### Course content (courses, modules, submodules, codelabs)

| Action                                                                 | Coach                                   | Student                                          |
|------------------------------------------------------------------------|-----------------------------------------|--------------------------------------------------|
| Create / edit a course, add modules, submodules, codelabs, ...         | **Any coach**, also during a running training | No                                         |
| View courses and their modules, submodules, codelabs                   | Yes                                     | **Only courses linked to their own classes** (separate "courses" tab) |

### Class overview

| Information                                    | Coach of the class | Student in the class          |
|------------------------------------------------|--------------------|-------------------------------|
| Coaches of the class                           | Yes                | Yes                           |
| Names and email addresses of the students      | Yes                | Yes (fellow students)         |
| Own progress (and click through to details)    | —                  | Yes                           |
| Progress of **other** students                 | **Yes, only the students of this class** | **No, never** |

### Progress outside a class

- A coach may see the progress of **every** student, but **not** in the class overview: that
  view only shows the students of that class. Students outside the coach's classes are found
  through a separate coach dashboard/search (design still to be decided).

### Roles

- **Admin** only creates coach accounts. Admins have no role in classes, courses or progress.

## 6. Progress

- Progress is a status **per student per codelab**.
  Statuses (from PRO-1): Not started, Busy, Feedback needed, Stuck, Testing, Refactoring, Done.
- Because progress belongs to the codelab and not to the course: if the same codelab appears in
  several submodules or courses, marking it done **once** marks it done **everywhere**.
- Only **Done** counts as completed.
- Percentage of a module = codelabs with status Done / all **distinct** codelabs in the module
  (through its submodules). A codelab that appears in two submodules of the same module counts
  once. Submodule and course percentages work the same way.
- These percentages are **calculated**, not stored — except in a snapshot (§7).

## 7. Completed classes and snapshots

- Coaches keep changing courses (e.g. a submodule is added). A completed class must **not**
  be affected by such changes: a student who finished a class must not drop from 100 % to 80 %
  a year later because content was added.
- Therefore, when a coach marks a class as completed, a **snapshot** is stored.
- The snapshot contains **only**:
  - which modules the course had at that moment;
  - per student, the percentage completed for each module.
- Codelabs, submodules and other details are **not** part of the snapshot.
- For a completed class, the student only sees that snapshot (modules + percentages),
  never the live course.
- **Reopening** a completed class deletes its snapshot; the class shows the live course again.
  Completing it again takes a new snapshot.

## 8. Codelab discussions (CDD-2)

- On the detail of a codelab, students and coaches can start a **post**. Others can **reply**
  to a post. Replies are **one level deep**: you cannot reply to a reply, only to the post.
  A post and its replies form a **thread**, shown oldest first.
- A post belongs to **one class and one codelab**. The same codelab in another class has its own,
  separate discussion. A student in several classes picks the class they post in.
- **Who sees a thread:** the students of that class and **every coach**.
- **Who can post or reply:** the students of that class and **every coach**.
- A student can write **several** posts per codelab.
- Posts and replies have a text of **at most 1000 characters** and an optional **mood**.
- Editing and deleting posts or replies is **not supported** for now.
- Once classes can be marked completed (§7), nobody can post or reply in a **completed** class.

## 9. Deviations from Stories.md

| Story        | What the story says                               | What we do                                                   |
|--------------|---------------------------------------------------|--------------------------------------------------------------|
| CLA-1        | Class is "tied to that specific coach"            | The creator becomes the first coach; more coaches can join or be added. |
| CLA-2        | "Every student is a member of a class"            | A student joins one or more classes themselves.              |
| MOD-1, SUB-1 | Module "connected to a specific course", submodule "tied to the upper module" | Modules and submodules can have several parents (§3). |
| MOD-3, SUB-3, COD-3 | Students see "all" modules/submodules/codelabs | Only those of courses linked to the student's classes.     |
| COU-3        | "all courses in a module"                         | Means: all modules of a course.                              |
| PRO-1        | Progress on "the codelabs overview page"          | Progress is per codelab and shared across courses (§6).      |
| PRO-5        | Done **or Feedback needed** counts as progress    | Only Done counts.                                            |
| PRO-5        | Coach sees progress of "all students"             | Class view: only that class. Other students via a separate dashboard (§5). |
| CDD-2        | A "personal comment" on a codelab                 | A discussion per class and codelab, with posts and one level of replies, visible to the class and all coaches (§8). |

## 10. Open questions

Answers are moved into the sections above once decided.

- **Removing members:** can a coach remove a student or coach from a class? Not needed for now;
  to be decided later.
