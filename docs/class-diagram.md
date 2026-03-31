# SLCAS Class Diagram

This diagram reflects the part I want to emphasize most in my submission: I did not only build a library app, I built a library app that clearly applies **DSA and OOP together**. That is why the diagram highlights not just the class hierarchy, but also where I used `ArrayList`, `Queue`, `Stack`, arrays, search algorithms, sorting algorithms, and recursion.

```mermaid
classDiagram
    class Borrowable {
        <<interface>>
        +borrow(user, borrowDate, loanDays)
        +returnItem(user, returnDate)
        +reserve(userId)
        +isAvailable()
    }

    class LibraryItem {
        <<abstract>>
        -id : String
        -title : String
        -year : int
        -category : String
        -totalCopies : int
        -availableCopies : int
        -borrowCount : int
        -accessCount : int
        -reservationQueue : Queue~String~
        +getContributor() String
        +getSubtitle() String
        +toMap() Map
        +copy() LibraryItem
    }

    class Book {
        -author : String
        -isbn : String
        -genre : String
    }

    class Magazine {
        -publisher : String
        -issueNumber : String
        -month : String
    }

    class Journal {
        -author : String
        -volume : String
        -issueNumber : String
        -doi : String
    }

    class UserAccount {
        -id : String
        -name : String
        -email : String
        -role : UserRole
        -activeLoanRecordIds : ArrayList~String~
        -borrowingHistoryIds : ArrayList~String~
    }

    class BorrowRecord {
        -recordId : String
        -itemId : String
        -userId : String
        -borrowDate : LocalDate
        -dueDate : LocalDate
        -returnDate : LocalDate
        -status : BorrowStatus
    }

    class AdminAction {
        -type : AdminActionType
        -targetId : String
        -targetIndex : int
        -beforeState : Map
        -afterState : Map
    }

    class LibraryDatabase {
        -items : ArrayList~LibraryItem~
        -users : ArrayList~UserAccount~
        -transactions : ArrayList~BorrowRecord~
        -adminUndoStack : Stack~AdminAction~
        -mostAccessedCache : LibraryItem[]
        -currentSortField : SortField
        -currentSortAlgorithm : SortAlgorithm
        -sorted : boolean
    }

    class LibraryManager {
        -database : LibraryDatabase
        -borrowController : BorrowController
        -searchEngine : SearchEngine
        -sortEngine : SortEngine
        -reportController : ReportController
        -fileHandler : FileHandler
        +initialize()
        +borrowItem(userId, itemId)
        +returnItem(recordId)
        +searchItems(query, field, mode)
        +sortItems(field, algorithm)
    }

    class SearchEngine {
        +search(items, query, field, mode, sorted, currentSortField) SearchResult
        -linearSearch(items, query, field) List
        -binarySearch(items, query, field, sorted, currentSortField) SearchResult
        -recursiveSearch(items, query, field, index, matches) List
    }

    class SortEngine {
        +sort(items, field, algorithm)
        -insertionSort(items, field)
        -mergeSort(items, field) List
        -merge(left, right, field) List
    }

    class BorrowController {
        +borrowItem(database, userId, itemId, borrowDate, loanDays)
        +returnItem(database, recordId, returnDate)
        +reserveItem(database, userId, itemId)
        +refreshOverdueStatuses(database, referenceDate)
    }

    class ReportController {
        +getSummary(database, referenceDate)
        +getMostBorrowedItems(database, limit)
        +getUsersWithOverdueItems(database, referenceDate)
        +getCategoryDistribution(database)
        -recursiveCategoryCount(items, index, counts) Map
    }

    class FileHandler {
        +saveDatabase(database)
        +loadDatabase() LoadedState
        +writeTextFile(path, contents)
    }

    Borrowable <|.. LibraryItem
    LibraryItem <|-- Book
    LibraryItem <|-- Magazine
    LibraryItem <|-- Journal
    LibraryDatabase *-- LibraryItem
    LibraryDatabase *-- UserAccount
    LibraryDatabase *-- BorrowRecord
    LibraryDatabase *-- AdminAction
    LibraryManager *-- LibraryDatabase
    LibraryManager *-- BorrowController
    LibraryManager *-- SearchEngine
    LibraryManager *-- SortEngine
    LibraryManager *-- ReportController
    LibraryManager *-- FileHandler
    SearchEngine ..> LibraryItem : searches
    SortEngine ..> LibraryItem : sorts
    BorrowController ..> BorrowRecord : creates/updates
    BorrowController ..> UserAccount : validates
    ReportController ..> LibraryItem : counts
    BorrowRecord --> LibraryItem : itemId
    BorrowRecord --> UserAccount : userId
```

## What I Am Emphasizing In This Diagram

- I used **inheritance** through `LibraryItem`, `Book`, `Magazine`, and `Journal`.
- I used an **interface** through `Borrowable`.
- I used **composition** through `LibraryDatabase`.
- I used **ArrayList** for the main collections.
- I used a **Queue** for reservations.
- I used a **Stack** for undo operations.
- I used a fixed-size **array** for the most-accessed-item cache.
- I used **linear search, binary search, and recursive search** in `SearchEngine`.
- I used **insertion sort and merge sort** in `SortEngine`.
- I used **recursion** again in `ReportController` for category counting.
