# kawaii音声の制作記録

2026-11-01。利用者が試聴して選んだ `kw_praise_01-zephyr-punchy-slightly-higher` を声の基準とする。
声は **Zephyr**、モデルは **Gemini 3.8 Flash TTS (`gemini-3.8-flash-tts`)**。
Gemini API CLI 0.4.5で生成する。声の高さは中音域からほんの少し高め。
声の張り・勢い・アクセントで元気さを出し、歯切れとリズムを重視する。語尾は伸ばさない。
甲高い裏声、猫撫で声、鼻声、息っぽい響きは避ける。

## 再生成と加工

全68本の読み・上限秒数・共通スタイル・カテゴリ別指示は
[`kawaii-voice-pack.json`](kawaii-voice-pack.json) に記録する。
`kw_praise_01` は利用者が採用したサンプルそのものを使う。
原音の無音を整理し、必要な場合は音程を保つ `atempo` で短くする。
速い読みの再生成を先に試し、過度な時間圧縮（1.85倍超）はエラーにする。
音量を-16 LUFS、ピークを-1.5 dBTPの目標でそろえ、48 kHz・モノラル・64 kbpsのOGG/Opusへ変換する。
69本目の `kw_shutter` は短いクリックと高音のきらめきを数式から合成した独自の効果音で、外部音源は使わない。
次の褒め言葉まで100 msしかないため、シャッター音を85 msに収める。

```sh
python3 tools/build_voice_pack.py --ffmpeg /path/to/ffmpeg --jobs 2
```

`gemini-api` の通常の認証設定を使う。APIキーをスクリプト・アプリ・Gitには保存しない。
APIへのリクエスト、原音、生成時の使用量、処理途中の音声はGit対象外の `build/voice-pack/` に保存する。
完成音源は `app/src/main/res/raw/kw_*.ogg`、長さ・加工倍率・SHA-256は
`kawaii-voice-pack-report.json` に記録する。部分的な再生成は `--only kw_pose_01` のように指定する。

全69ファイルを生成済み。音声素材の合計サイズは682,214バイト。
OGG/Opusとしてのデコード、台本の上限時間、無音やPCMクリッピングの有無を検査した。
今回の時間圧縮は最大約1.51倍で、通常の撮影スケジュールは変更していない。
試聴と機械的な検査は別であり、全セリフの聞き取りや実機での音声・撮影の同期は端末で確認する。

```sh
python3 tools/verify_voice_pack.py --ffmpeg /path/to/ffmpeg --ffprobe /path/to/ffprobe \
  --preview build/voice-pack/all-preview.wav
```

## 利用条件の確認

2026-11-01、生成前に [Gemini API追加利用規約](https://ai.google.dev/gemini-api/terms) の
「Use of Generated Content」を確認した。Googleは生成コンテンツの所有権を主張しないとしている。
生成物の使用と共有については利用者側が責任を負い、同様のコンテンツが他者にも生成される場合がある。
アプリの独自台本から生成した音声と独自合成の効果音を、このプロジェクトのGPL-3.0に従って
アプリとともに複製・変更・再配布できる素材として収録する。
この記録はGoogleが出力の著作権成立や第三者の権利を保証するという意味ではない。
Googleのサービス自体やZephyrの音声モデルを再配布するものではない。
アプリ内のクレジットでもGemini TTSによる合成音声であることを表示する。

声の制御には [公式TTSガイド](https://ai.google.dev/gemini-api/docs/speech-generation) の
`speech_metadata.style` を使用し、読み上げ本文と演技指示を分ける。
