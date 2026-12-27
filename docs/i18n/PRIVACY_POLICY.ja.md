# プライバシーポリシー — SlabYard

**発効日:** 2026年4月1日  
**開発者:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**登録住所:** 89 Queens Head Road, Birmingham, UK

SlabYard (`com.northfield.slabyard`) は、コンクリート体積、配筋スケジュール、打設見積のオフラインファースト推定ツールとして設計されています。当社はデータ収集を最小限に抑え、サードパーティの広告SDKやアナリティクストラッカーを含みません。

## 1. ローカル端末内ストレージ
- 現場データ、スラブ/基礎の計算結果、ローカルの生コンプラントプリセット、会社の見積ヘッダー設定は、Android RoomおよびJetpack DataStoreを使用してデバイス内にローカル保存されます。
- 基本的な計算機、配筋グリッド、CSV/JSON/PDFエクスポート、Glanceホームウィジェット、打設タイマー通知は、インターネット接続なし・アカウント作成の強制なしで完全に動作します。

## 2. オプションのクラウド同期 & 認証
- 「同期 & Pro」画面で明示的に**Googleでサインイン**を選択した場合、SlabYardは契約者アカウントの認証目的でのみAndroid Credential ManagerとFirebase Authentication (`fleet-02-maani`, テナント `slab-yard-te4h5`) を使用します。
- **バックアップを送信**または**バックアップを取得**をタップすると、プロジェクト台帳やプラントプリセットは、認証されたユーザーID (`users/{uid}/projects`) にスコープされた専用のCloud Firestoreデータベース (`slab-yard`) に同期されます。

## 3. オプションのAI写真拾い出し
- ProユーザーがAndroidフォトピッカー経由で**スケッチ写真をスキャン**を呼び出すと、選択された画像はコンクリート寸法、配筋ピッチ、$/yd³を編集可能な現場クリップボードに抽出する目的でのみ、Firebase AI Logic (`gemini-2.5-flash`) を介して送信されます。
- SlabYardはバックグラウンド写真権限を要求しません (`READ_MEDIA_IMAGES` は要求されず、ユーザーが選択した単一の写真に対するシステムフォトピッカーURIアクセスのみを使用します)。

## 4. Google Play 課金
- オプションのProアップグレード (`slabyard_pro_monthly`, `slabyard_pro_yearly`, `slabyard_pro_lifetime`) は、Google Play Billingライブラリによって独占的に処理されます。Northfield Software LTDは、お客様の決済カード詳細を受信・保存することはありません。

## 5. 通知
- 通知権限 (`POST_NOTIFICATIONS`) は、コンクリート納入および硬化ウィンドウ中に警告を発するオプションの打設スケジュールタイマーを開始する場合にのみ要求されます。

## 6. データ削除 & お問い合わせ
- アプリ内でいつでもサインアウトまたは打設エントリーの削除を行うことができます。オプションでクラウド同期されたプロジェクトレコードの削除をリクエストするには、アカウントのメールアドレスを添えて `maanindersinghsidhu@gmail.com` までメールでお問い合わせください。
