# Rental Skillcheck — レンタル予約バックエンド（抜粋）

機材・車両のレンタル（貸出）を扱うバックエンドの一部です。コードレビューの題材として、ドメイン層〜コントローラ層の代表的なスライスを抜粋しています。

> このコードは **読解用** です。ビルド・実行できる必要はありません。一部の依存（DB・Web フレームワーク等）は省略または簡略化しています。

## ドメイン概要（ユビキタス言語）

- **Rental（貸出）** … 利用者が 1 つの在庫を、ある期間借りる予約。状態を持つ（予約済 → 受取済 → 返却済 など）。
- **RentalItem（貸出品目）** … 車両や機材の「型」。同型の在庫数を `capacity`（同時に貸せる台数）として持つ。
- **Station（拠点）** … 貸出品目が置かれる拠点。
- **RentalPeriod（貸出期間）** … 受取日時（`pickUpAt`）と返却日時（`returnAt`）の値オブジェクト。単位・営業時間・最小貸出時間の制約を持つ。
- **capacity（容量）** … 同型在庫の数。重なる期間の貸出が容量を超えると、新規の貸出はできない。

技術スタックは Kotlin / Spring（パッケージは `domain` / `usecase` / `adapter` / `controller`）。主なユースケースは **貸出の新規作成**（`POST /rentals`）で、`RentalController` → `RentalCreateUseCase` → ドメイン各クラス（`RentalPeriod` / `RentalDomainService` / `Rental`）と辿ると全体の流れを追えます。
