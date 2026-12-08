package com.aamaker.app.i18n

/**
 * Centralized 11-language localization for the AARE Car OS & Car Connection Mode Switcher
 * (`EN`, `VI`, `ZH`, `ES`, `HI`, `AR`, `PT`, `RU`, `JA`, `DE`, `FR`), strictly following Project Rule #1.
 */
data class AareIntegrationStrings(
    val language: AppLanguage,
    val menuTitle: String,
    val menuSubtitle: String,
    val screenTitle: String,
    val screenSubtitle: String,

    val modeSectionTitle: String,
    val modeGoogleAaTitle: String,
    val modeGoogleAaDesc: String,
    val modeAareOsTitle: String,
    val modeAareOsDesc: String,
    val modeAareDirectStageTitle: String,
    val modeAareDirectStageDesc: String,

    val statusCardTitle: String,
    val statusUsbInterceptLabel: String,
    val statusUsbActive: String,
    val statusUsbInactive: String,
    val statusGearheadLabel: String,
    val statusGearheadEnabled: String,
    val statusGearheadDisabled: String,
    val statusGearheadMissing: String,
    val statusProjectionLabel: String,

    val autoFreezeTitle: String,
    val autoFreezeDesc: String,
    val btnFreezeGearhead: String,
    val btnUnfreezeGearhead: String,
    val btnOpenGearheadInfo: String,

    val wiredPriorityBadge: String,
    val wirelessToggleTitle: String,
    val wirelessToggleDesc: String,
    val allPhoneAppsToggleTitle: String,
    val allPhoneAppsToggleDesc: String,
    val allowDrivingToggleTitle: String,
    val allowDrivingToggleDesc: String,
    val splitScreenToggleTitle: String,
    val splitScreenToggleDesc: String,

    val certSectionTitle: String,
    val certSectionHint: String,
    val certGoogleReady: String,
    val certSelfSignedOnly: String,
    val certValidUntilFormat: String,
    val certExpiredTag: String,
    val btnExtractFromGearhead: String,
    val btnDownloadOnlineCert: String,
    val btnImportCertOrApk: String,
    val btnRemoveCert: String,

    val actionsSectionTitle: String,
    val btnOpenAareSettings: String,
    val btnPreviewCarScreen: String,
    val btnGrantPermissionsShizuku: String,

    val msgExtractSuccess: String,
    val msgDownloadSuccess: String,
    val msgImportSuccess: String,
    val msgOperationFailedFormat: String,
    val msgModeSwitched: String
) {
    val embeddedAareSettingsDesc: String
        get() = when (language) {
            AppLanguage.EN -> "All CAR OS settings (Car screen, Apps & Dock order, Voice assistant, Messages, Car audio, Video & Wireless, OBD2/Car data, Smart Home, and Advanced tools) are synchronized directly here."
            AppLanguage.VI -> "Toàn bộ cài đặt chi tiết của CAR OS (Màn hình xe, Ứng dụng & thứ tự thanh Dock, Trợ lý giọng nói, Tin nhắn, Âm thanh xe hơi, Kết nối & Video, Dữ liệu xe/OBD2, Nhà thông minh và Nâng cao) được đồng bộ trực tiếp ngay tại đây."
            AppLanguage.ZH -> "所有 CAR OS 详细设置（车机屏幕、应用与导航栏顺序、语音助手、消息、车载音频、无线与视频、OBD2 车辆数据、智能家居及高级选项）均直接在此同步管理。"
            AppLanguage.ES -> "Todos los ajustes de CAR OS (Pantalla del coche, Apps y orden del Dock, Asistente de voz, Mensajes, Audio del coche, Vídeo e Inalámbrico, Datos/OBD2, Hogar inteligente y Avanzado) están sincronizados directamente aquí."
            AppLanguage.HI -> "सभी CAR OS सेटिंग्स (कार स्क्रीन, ऐप्स व डॉक क्रम, वॉइस असिस्टेंट, संदेश, कार ऑडियो, वीडियो व वायरलेस, OBD2/कार डेटा, स्मार्ट होम और उन्नत विकल्प) सीधे यहीं सिंक हैं।"
            AppLanguage.AR -> "جميع إعدادات CAR OS التفصيلية (شاشة السيارة، التطبيقات وترتيب الشريط، المساعد الصوتي، الرسائل، صوت السيارة، الفيديو واللاسلكي، بيانات السيارة/OBD2، المنزل الذكي والإعدادات المتقدمة) متزامنة مباشرة هنا."
            AppLanguage.PT -> "Todas as configurações do CAR OS (Tela do carro, Apps e ordem do Dock, Assistente de voz, Mensagens, Áudio automotivo, Vídeo e Sem fio, Dados/OBD2, Casa inteligente e Avançado) estão sincronizadas diretamente aqui."
            AppLanguage.RU -> "Все настройки CAR OS (экран авто, приложения и порядок Dock, голосовой ассистент, сообщения, аудио в авто, видео и беспроводная связь, данные авто/OBD2, умный дом и расширенные параметры) синхронизированы прямо здесь."
            AppLanguage.JA -> "CAR OS のすべての設定（車載画面、アプリと Dock の並び順、音声アシスタント、メッセージ、車載オーディオ、映像・ワイヤレス、車両データ/OBD2、スマートホーム、詳細設定）はここで直接同期・管理できます。"
            AppLanguage.DE -> "Alle CAR OS-Einstellungen (Fahrzeugbildschirm, Apps & Dock-Reihenfolge, Sprachassistent, Nachrichten, Auto-Audio, Video & Kabellos, Fahrzeugdaten/OBD2, Smart Home und Erweitert) sind direkt hier synchronisiert."
            AppLanguage.FR -> "Tous les paramètres CAR OS (Écran voiture, Applications et ordre du Dock, Assistant vocal, Messages, Audio auto, Vidéo et Sans fil, Données véhicule/OBD2, Maison connectée et Avancé) sont synchronisés directement ici."
        }

    val btnDisconnectCarSession: String
        get() = when (language) {
            AppLanguage.EN -> "Disconnect Car"
            AppLanguage.VI -> "Ngắt kết nối xe"
            AppLanguage.ZH -> "断开车机连接"
            AppLanguage.ES -> "Desconectar coche"
            AppLanguage.HI -> "कार डिस्कनेक्ट करें"
            AppLanguage.AR -> "قطع الاتصال بالسيارة"
            AppLanguage.PT -> "Desconectar carro"
            AppLanguage.RU -> "Отключить авто"
            AppLanguage.JA -> "車両との接続を切断"
            AppLanguage.DE -> "Verbindung trennen"
            AppLanguage.FR -> "Déconnecter la voiture"
        }

    val btnTrustHeadUnit: String
        get() = when (language) {
            AppLanguage.EN -> "Trust Head Unit"
            AppLanguage.VI -> "Tin tưởng màn hình xe"
            AppLanguage.ZH -> "信任此车机"
            AppLanguage.ES -> "Confiar en pantalla"
            AppLanguage.HI -> "हेड यूनिट पर भरोसा करें"
            AppLanguage.AR -> "الوثوق بشاشة السيارة"
            AppLanguage.PT -> "Confiar na multimídia"
            AppLanguage.RU -> "Доверять ГУ"
            AppLanguage.JA -> "この車載機を信頼"
            AppLanguage.DE -> "Head-Unit vertrauen"
            AppLanguage.FR -> "Faire confiance à l'écran"
        }

    val liveBannerConnectedTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Connected to Car"
            AppLanguage.VI -> "Đã kết nối với xe"
            AppLanguage.ZH -> "已连接到车机"
            AppLanguage.ES -> "Conectado al coche"
            AppLanguage.HI -> "कार से कनेक्टेड"
            AppLanguage.AR -> "متصل بالسيارة"
            AppLanguage.PT -> "Conectado ao carro"
            AppLanguage.RU -> "Подключено к автомобилю"
            AppLanguage.JA -> "車両に接続済み"
            AppLanguage.DE -> "Mit Fahrzeug verbunden"
            AppLanguage.FR -> "Connecté à la voiture"
        }

    val liveBannerConnectingTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Connecting to Car…"
            AppLanguage.VI -> "Đang kết nối với xe…"
            AppLanguage.ZH -> "正在连接车机…"
            AppLanguage.ES -> "Conectando al coche…"
            AppLanguage.HI -> "कार से कनेक्ट हो रहा है…"
            AppLanguage.AR -> "جارٍ الاتصال بالسيارة…"
            AppLanguage.PT -> "Conectando ao carro…"
            AppLanguage.RU -> "Подключение к автомобилю…"
            AppLanguage.JA -> "車両に接続中…"
            AppLanguage.DE -> "Verbinde mit Fahrzeug…"
            AppLanguage.FR -> "Connexion à la voiture…"
        }

    val liveBannerDisconnectedTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Not Connected to Car"
            AppLanguage.VI -> "Chưa kết nối với xe"
            AppLanguage.ZH -> "尚未连接车机"
            AppLanguage.ES -> "No conectado al coche"
            AppLanguage.HI -> "कार से कनेक्ट नहीं है"
            AppLanguage.AR -> "غير متصل بالسيارة"
            AppLanguage.PT -> "Não conectado ao carro"
            AppLanguage.RU -> "Не подключено к автомобилю"
            AppLanguage.JA -> "車両未接続"
            AppLanguage.DE -> "Nicht mit Fahrzeug verbunden"
            AppLanguage.FR -> "Non connecté à la voiture"
        }

    val liveBannerDisconnectedHintAare: String
        get() = when (language) {
            AppLanguage.EN -> "Plug your phone into the car's USB Android Auto port (or connect wirelessly if enabled) to start CAR OS."
            AppLanguage.VI -> "Hãy cắm cáp USB vào cổng Android Auto của xe (hoặc kết nối không dây nếu đã bật) để bắt đầu chiếu CAR OS."
            AppLanguage.ZH -> "请通过数据线插入车机的 Android Auto USB 接口（或使用无线连接）以启动 CAR OS。"
            AppLanguage.ES -> "Conecta el teléfono al puerto USB Android Auto del coche (o por vía inalámbrica) para iniciar CAR OS."
            AppLanguage.HI -> "CAR OS शुरू करने के लिए फ़ोन को कार के Android Auto USB पोर्ट से जोड़ें (या वायरलेस कनेक्ट करें)।"
            AppLanguage.AR -> "قم بتوصيل هاتفك بمنفذ USB Android Auto في السيارة (أو لاسلكياً) لبدء تشغيل CAR OS."
            AppLanguage.PT -> "Conecte o telefone à porta USB Android Auto do carro (ou sem fio) para iniciar o CAR OS."
            AppLanguage.RU -> "Подключите телефон к USB-порту Android Auto автомобиля (или по беспроводной сети) для запуска CAR OS."
            AppLanguage.JA -> "車両の Android Auto USB ポートにケーブルを接続（またはワイヤレス接続）すると CAR OS が起動します。"
            AppLanguage.DE -> "Telefon per USB am Android-Auto-Anschluss des Autos anschließen (oder kabellos verbinden), um CAR OS zu starten."
            AppLanguage.FR -> "Branchez le téléphone au port USB Android Auto du véhicule (ou sans fil) pour démarrer CAR OS."
        }

    val liveBannerDisconnectedHintGoogleAa: String
        get() = when (language) {
            AppLanguage.EN -> "Plug your phone into the car or connect to Google Android Auto to launch Car Stage & AnyAuto."
            AppLanguage.VI -> "Hãy kết nối điện thoại với xe qua Google Android Auto (USB hoặc Không dây) để sử dụng Car Stage & AnyAuto."
            AppLanguage.ZH -> "请通过 Google Android Auto（USB 或无线）连接车机以使用 Car Stage 与 AnyAuto。"
            AppLanguage.ES -> "Conecta tu teléfono al coche mediante Google Android Auto (USB o inalámbrico)."
            AppLanguage.HI -> "Car Stage और AnyAuto चलाने के लिए Google Android Auto के माध्यम से कार से कनेक्ट करें।"
            AppLanguage.AR -> "قم بتوصيل هاتفك بالسيارة عبر Google Android Auto لتشغيل Car Stage وAnyAuto."
            AppLanguage.PT -> "Conecte seu telefone ao carro via Google Android Auto (USB ou sem fio)."
            AppLanguage.RU -> "Подключите телефон к автомобилю через Google Android Auto (USB или беспроводная связь)."
            AppLanguage.JA -> "Google Android Auto（USB またはワイヤレス）で車両に接続してください。"
            AppLanguage.DE -> "Verbinden Sie Ihr Telefon über Google Android Auto (USB oder kabellos) mit dem Fahrzeug."
            AppLanguage.FR -> "Connectez votre téléphone au véhicule via Google Android Auto (USB ou sans fil)."
        }

    val liveBannerConnectedGoogleAaSubtitle: String
        get() = when (language) {
            AppLanguage.EN -> "Active session via Google Android Auto"
            AppLanguage.VI -> "Đang kết nối phiên qua Google Android Auto"
            AppLanguage.ZH -> "已通过 Google Android Auto 建立车机会话"
            AppLanguage.ES -> "Sesión activa mediante Google Android Auto"
            AppLanguage.HI -> "Google Android Auto के माध्यम से सक्रिय सत्र"
            AppLanguage.AR -> "جلسة نشطة عبر Google Android Auto"
            AppLanguage.PT -> "Sessão ativa via Google Android Auto"
            AppLanguage.RU -> "Активная сессия через Google Android Auto"
            AppLanguage.JA -> "Google Android Auto 経由で接続中"
            AppLanguage.DE -> "Aktive Sitzung über Google Android Auto"
            AppLanguage.FR -> "Session active via Google Android Auto"
        }

    val topBadgeConnected: String
        get() = when (language) {
            AppLanguage.EN -> "Car Connected"
            AppLanguage.VI -> "Đã kết nối xe"
            AppLanguage.ZH -> "已连车机"
            AppLanguage.ES -> "Conectado"
            AppLanguage.HI -> "कार कनेक्टेड"
            AppLanguage.AR -> "متصل"
            AppLanguage.PT -> "Conectado"
            AppLanguage.RU -> "Подключено"
            AppLanguage.JA -> "車両接続中"
            AppLanguage.DE -> "Verbunden"
            AppLanguage.FR -> "Connecté"
        }

    val topBadgeDisconnected: String
        get() = when (language) {
            AppLanguage.EN -> "Disconnected"
            AppLanguage.VI -> "Chưa kết nối"
            AppLanguage.ZH -> "未连车机"
            AppLanguage.ES -> "Sin coche"
            AppLanguage.HI -> "डिस्कनेक्टेड"
            AppLanguage.AR -> "غير متصل"
            AppLanguage.PT -> "Desconectado"
            AppLanguage.RU -> "Нет связи"
            AppLanguage.JA -> "未接続"
            AppLanguage.DE -> "Getrennt"
            AppLanguage.FR -> "Déconnecté"
        }

    val connectModeSimpleTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Connect Mode"
            AppLanguage.VI -> "Chế độ kết nối"
            AppLanguage.ZH -> "连接模式"
            AppLanguage.ES -> "Modo de conexión"
            AppLanguage.HI -> "कनेक्ट मोड"
            AppLanguage.AR -> "وضع الاتصال"
            AppLanguage.PT -> "Modo de conexão"
            AppLanguage.RU -> "Режим подключения"
            AppLanguage.JA -> "接続モード"
            AppLanguage.DE -> "Verbindungsmodus"
            AppLanguage.FR -> "Mode de connexion"
        }

    val advancedSettingsTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Advanced Settings"
            AppLanguage.VI -> "Cài đặt nâng cao"
            AppLanguage.ZH -> "高级设置"
            AppLanguage.ES -> "Ajustes avanzados"
            AppLanguage.HI -> "उन्नत सेटिंग्स"
            AppLanguage.AR -> "الإعدادات المتقدمة"
            AppLanguage.PT -> "Configurações avançadas"
            AppLanguage.RU -> "Расширенные настройки"
            AppLanguage.JA -> "詳細設定"
            AppLanguage.DE -> "Erweiterte Einstellungen"
            AppLanguage.FR -> "Paramètres avancés"
        }

    val advancedSettingsSubtitle: String
        get() = when (language) {
            AppLanguage.EN -> "CAR OS screen, apps, audio, video, OBD2 customization & mTLS certificates"
            AppLanguage.VI -> "Tùy chỉnh màn hình xe, ứng dụng, âm thanh, video, OBD2 của CAR OS & chứng chỉ mTLS"
            AppLanguage.ZH -> "CAR OS 车机画面、应用、音频、视频、OBD2 详细定制与 mTLS 证书"
            AppLanguage.ES -> "Personalización de pantalla, apps, audio, vídeo, OBD2 de CAR OS y certificados mTLS"
            AppLanguage.HI -> "CAR OS स्क्रीन, ऐप्स, ऑडियो, वीडियो, OBD2 कस्टमाइज़ेशन और mTLS प्रमाणपत्र"
            AppLanguage.AR -> "تخصيص شاشة وتطبيقات وصوت وفيديو وOBD2 لـ CAR OS وشهادات mTLS"
            AppLanguage.PT -> "Personalização de tela, apps, áudio, vídeo, OBD2 do CAR OS e certificados mTLS"
            AppLanguage.RU -> "Настройка экрана, приложений, аудио, видео, OBD2 в CAR OS и mTLS-сертификаты"
            AppLanguage.JA -> "CAR OS の画面・アプリ・音声・映像・OBD2 カスタマイズと mTLS 証明書"
            AppLanguage.DE -> "CAR OS-Bildschirm-, App-, Audio-, Video-, OBD2-Anpassung & mTLS-Zertifikate"
            AppLanguage.FR -> "Personnalisation écran, apps, audio, vidéo, OBD2 de CAR OS et certificats mTLS"
        }

    val quickOptionsTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Quick Options"
            AppLanguage.VI -> "Tùy chọn nhanh"
            AppLanguage.ZH -> "快捷选项"
            AppLanguage.ES -> "Opciones rápidas"
            AppLanguage.HI -> "त्वरित विकल्प"
            AppLanguage.AR -> "خيارات سريعة"
            AppLanguage.PT -> "Opções rápidas"
            AppLanguage.RU -> "Быстрые параметры"
            AppLanguage.JA -> "クイック設定"
            AppLanguage.DE -> "Schnelloptionen"
            AppLanguage.FR -> "Options rapides"
        }

    val systemIntegrationSectionTitle: String
        get() = when (language) {
            AppLanguage.EN -> "System Integration & Tools"
            AppLanguage.VI -> "Tích hợp hệ thống & Công cụ"
            AppLanguage.ZH -> "系统集成与工具"
            AppLanguage.ES -> "Integración del sistema y herramientas"
            AppLanguage.HI -> "सिस्टम इंटीग्रेशन व टूल्स"
            AppLanguage.AR -> "تكامل النظام والأدوات"
            AppLanguage.PT -> "Integração do sistema e ferramentas"
            AppLanguage.RU -> "Системная интеграция и инструменты"
            AppLanguage.JA -> "システム連携・ツール"
            AppLanguage.DE -> "Systemintegration & Werkzeuge"
            AppLanguage.FR -> "Intégration système et outils"
        }

    val previewCarScreenDesc: String
        get() = when (language) {
            AppLanguage.EN -> "Open a live virtual car screen preview on your phone"
            AppLanguage.VI -> "Mở cửa sổ mô phỏng màn hình ô tô trực tiếp trên điện thoại"
            AppLanguage.ZH -> "在手机上直接打开实时车机虚拟预览窗口"
            AppLanguage.ES -> "Abrir vista previa virtual de la pantalla del coche en el móvil"
            AppLanguage.HI -> "फ़ोन पर लाइव वर्चुअल कार स्क्रीन पूर्वावलोकन खोलें"
            AppLanguage.AR -> "فتح نافذة معاينة افتراضية حية لشاشة السيارة على الهاتف"
            AppLanguage.PT -> "Abrir prévia virtual da tela do carro no celular"
            AppLanguage.RU -> "Открыть виртуальное окно предпросмотра экрана авто на телефоне"
            AppLanguage.JA -> "スマートフォン上で車載画面のリアルタイム仮想プレビューを開く"
            AppLanguage.DE -> "Live-Vorschau des Fahrzeugbildschirms auf dem Telefon öffnen"
            AppLanguage.FR -> "Ouvrir un aperçu virtuel de l'écran voiture sur le téléphone"
        }

    val shizukuPermissionTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Shizuku System Permissions"
            AppLanguage.VI -> "Quyền hệ thống Shizuku"
            AppLanguage.ZH -> "Shizuku 系统权限"
            AppLanguage.ES -> "Permisos del sistema Shizuku"
            AppLanguage.HI -> "Shizuku सिस्टम अनुमतियाँ"
            AppLanguage.AR -> "أذونات نظام Shizuku"
            AppLanguage.PT -> "Permissões do sistema Shizuku"
            AppLanguage.RU -> "Системные разрешения Shizuku"
            AppLanguage.JA -> "Shizuku システム権限"
            AppLanguage.DE -> "Shizuku-Systemberechtigungen"
            AppLanguage.FR -> "Autorisations système Shizuku"
        }

    val shizukuPermissionGranted: String
        get() = when (language) {
            AppLanguage.EN -> "All background permissions granted"
            AppLanguage.VI -> "Đã cấp toàn bộ quyền chạy nền"
            AppLanguage.ZH -> "已授予所有后台权限"
            AppLanguage.ES -> "Todos los permisos en segundo plano concedidos"
            AppLanguage.HI -> "सभी पृष्ठभूमि अनुमतियाँ प्रदान की गईं"
            AppLanguage.AR -> "تم منح جميع أذونات الخلفية"
            AppLanguage.PT -> "Todas as permissões em segundo plano concedidas"
            AppLanguage.RU -> "Все фоновые разрешения предоставлены"
            AppLanguage.JA -> "すべてのバックグラウンド権限が付与されています"
            AppLanguage.DE -> "Alle Hintergrundberechtigungen erteilt"
            AppLanguage.FR -> "Toutes les autorisations d'arrière-plan accordées"
        }

    val shizukuPermissionNeeded: String
        get() = when (language) {
            AppLanguage.EN -> "Grant permissions for optimal background execution"
            AppLanguage.VI -> "Cần cấp quyền để hoạt động ổn định nhất"
            AppLanguage.ZH -> "建议授予后台权限以确保最稳定的运行"
            AppLanguage.ES -> "Concede permisos para un funcionamiento óptimo"
            AppLanguage.HI -> "स्थिर संचालन के लिए अनुमतियाँ प्रदान करें"
            AppLanguage.AR -> "يُنصح بمنح الأذونات لضمان التشغيل المستقر"
            AppLanguage.PT -> "Conceda permissões para uma operação ideal"
            AppLanguage.RU -> "Предоставьте разрешения для стабильной работы"
            AppLanguage.JA -> "安定した動作のために権限の付与を推奨します"
            AppLanguage.DE -> "Berechtigungen für optimale Hintergrundausführung erteilen"
            AppLanguage.FR -> "Accordez les autorisations pour un fonctionnement optimal"
        }

    val noCertificatesInstalled: String
        get() = when (language) {
            AppLanguage.EN -> "No mTLS certificates installed"
            AppLanguage.VI -> "Chưa cài đặt chứng chỉ mTLS nào"
            AppLanguage.ZH -> "尚未安装任何 mTLS 证书"
            AppLanguage.ES -> "No hay certificados mTLS instalados"
            AppLanguage.HI -> "कोई mTLS प्रमाणपत्र स्थापित नहीं है"
            AppLanguage.AR -> "لا توجد شهادات mTLS مثبتة"
            AppLanguage.PT -> "Nenhum certificado mTLS instalado"
            AppLanguage.RU -> "Сертификаты mTLS не установлены"
            AppLanguage.JA -> "mTLS 証明書はインストールされていません"
            AppLanguage.DE -> "Keine mTLS-Zertifikate installiert"
            AppLanguage.FR -> "Aucun certificat mTLS installé"
        }

    val certExpiryPrefix: String
        get() = when (language) {
            AppLanguage.EN -> "Valid until: "
            AppLanguage.VI -> "Có hiệu lực đến: "
            AppLanguage.ZH -> "有效期至："
            AppLanguage.ES -> "Válido hasta: "
            AppLanguage.HI -> "वैधता: "
            AppLanguage.AR -> "صالح حتى: "
            AppLanguage.PT -> "Válido até: "
            AppLanguage.RU -> "Действителен до: "
            AppLanguage.JA -> "有効期限: "
            AppLanguage.DE -> "Gültig bis: "
            AppLanguage.FR -> "Valide jusqu'au : "
        }

    val wirelessSectionTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Wireless CAR OS (Bluetooth + Wi-Fi)"
            AppLanguage.VI -> "Kết nối CAR OS Không dây (Bluetooth + Wi-Fi)"
            AppLanguage.ZH -> "无线 CAR OS 连接 (蓝牙 + Wi-Fi)"
            AppLanguage.ES -> "CAR OS Inalámbrico (Bluetooth + Wi-Fi)"
            AppLanguage.HI -> "वायरलेस CAR OS (Bluetooth + Wi-Fi)"
            AppLanguage.AR -> "اتصال CAR OS اللاسلكي (Bluetooth + Wi-Fi)"
            AppLanguage.PT -> "CAR OS Sem Fio (Bluetooth + Wi-Fi)"
            AppLanguage.RU -> "Беспроводной CAR OS (Bluetooth + Wi-Fi)"
            AppLanguage.JA -> "ワイヤレス CAR OS 接続 (Bluetooth + Wi-Fi)"
            AppLanguage.DE -> "Kabelloses CAR OS (Bluetooth + Wi-Fi)"
            AppLanguage.FR -> "CAR OS Sans Fil (Bluetooth + Wi-Fi)"
        }

    val wirelessPermissionsMissingTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Wireless Permissions Needed"
            AppLanguage.VI -> "Cần cấp quyền kết nối không dây"
            AppLanguage.ZH -> "需要授予无线连接权限"
            AppLanguage.ES -> "Se requieren permisos inalámbricos"
            AppLanguage.HI -> "वायरलेस अनुमतियाँ आवश्यक हैं"
            AppLanguage.AR -> "مطلوب أذونات الاتصال اللاسلكي"
            AppLanguage.PT -> "Permissões sem fio necessárias"
            AppLanguage.RU -> "Требуются разрешения для беспроводной связи"
            AppLanguage.JA -> "ワイヤレス接続の権限が必要です"
            AppLanguage.DE -> "Berechtigungen für Kabellos erforderlich"
            AppLanguage.FR -> "Autorisations sans fil requises"
        }

    val wirelessPermissionsMissingDesc: String
        get() = when (language) {
            AppLanguage.EN -> "Grant Bluetooth & Nearby Wi-Fi / Location permissions so CAR OS can discover paired cars and join their Wi-Fi hotspot."
            AppLanguage.VI -> "Cấp quyền Thiết bị lân cận (Bluetooth, Wi-Fi) và Vị trí để CAR OS tìm xe đã ghép đôi và tự động kết nối điểm phát Wi-Fi của xe."
            AppLanguage.ZH -> "请授予蓝牙与附近 Wi-Fi / 位置权限，以便 CAR OS 发现已配对车机并加入车载 Wi-Fi 热点。"
            AppLanguage.ES -> "Concede permisos de Bluetooth y Wi-Fi cercano / Ubicación para descubrir coches vinculados y unirse a su red Wi-Fi."
            AppLanguage.HI -> "पेयर की गई कारों को खोजने और उनके Wi-Fi से जुड़ने के लिए Bluetooth और Nearby Wi-Fi / Location अनुमति दें।"
            AppLanguage.AR -> "امنح أذونات البلوتوث وشبكة Wi-Fi القريبة / الموقع ليتمكن CAR OS من اكتشاف السيارات المقترنة والاتصال بشبكتها."
            AppLanguage.PT -> "Conceda permissões de Bluetooth e Wi-Fi próximo / Localização para descobrir carros pareados e conectar ao Wi-Fi automotivo."
            AppLanguage.RU -> "Предоставьте разрешения Bluetooth и Wi-Fi рядом / Геолокации для поиска сопряжённых авто и подключения к их точке Wi-Fi."
            AppLanguage.JA -> "ペアリング済み車両の検出と車載 Wi-Fi への接続のため、Bluetooth と付近の Wi-Fi / 位置情報の権限を許可してください。"
            AppLanguage.DE -> "Bluetooth- und WLAN-/Standortberechtigungen erteilen, damit CAR OS gekoppelte Autos erkennt und sich mit deren WLAN verbindet."
            AppLanguage.FR -> "Accordez les autorisations Bluetooth et Wi-Fi à proximité / Localisation pour détecter les véhicules jumelés et rejoindre leur Wi-Fi."
        }

    val btnGrantWirelessPermissions: String
        get() = when (language) {
            AppLanguage.EN -> "Grant Permissions"
            AppLanguage.VI -> "Cấp quyền ngay"
            AppLanguage.ZH -> "立即授权"
            AppLanguage.ES -> "Conceder permisos"
            AppLanguage.HI -> "अनुमति दें"
            AppLanguage.AR -> "منح الأذونات"
            AppLanguage.PT -> "Conceder permissões"
            AppLanguage.RU -> "Выдать разрешения"
            AppLanguage.JA -> "権限を許可"
            AppLanguage.DE -> "Berechtigungen erteilen"
            AppLanguage.FR -> "Autoriser"
        }

    val wirelessProtocolLabel: String
        get() = when (language) {
            AppLanguage.EN -> "Handshake Protocol"
            AppLanguage.VI -> "Tương thích giao thức không dây"
            AppLanguage.ZH -> "无线握手兼容模式"
            AppLanguage.ES -> "Compatibilidad inalámbrica"
            AppLanguage.HI -> "वायरलेस हैंडशेक प्रोटोकॉल"
            AppLanguage.AR -> "توافق البروتوكول اللاسلكي"
            AppLanguage.PT -> "Compatibilidade sem fio"
            AppLanguage.RU -> "Совместимость протокола"
            AppLanguage.JA -> "ワイヤレス互換モード"
            AppLanguage.DE -> "Kabellos-Kompatibilität"
            AppLanguage.FR -> "Compatibilité sans fil"
        }

    val wirelessProtocolDesc: String
        get() = when (language) {
            AppLanguage.EN -> "Choose 'Adapter' if using an aftermarket USB wireless dongle (AAWireless, Carlinkit, Ottocast…); 'Auto' works for factory wireless cars."
            AppLanguage.VI -> "Chọn 'USB Box / Adapter' nếu bạn cắm cục chuyển không dây rời (Carlinkit, AAWireless, Ottocast…); để 'Tự động' cho màn hình xe có sẵn không dây."
            AppLanguage.ZH -> "若使用外接无线转换盒（Carlinkit、AAWireless 等）请选择“无线转换盒”；原厂无线车机保持“自动”即可。"
            AppLanguage.ES -> "Elige 'Adaptador' si usas un dongle inalámbrico USB externo (AAWireless, Carlinkit…); 'Auto' para pantallas con inalámbrico de serie."
            AppLanguage.HI -> "यदि आप बाहरी वायरलेस USB डोंगल (Carlinkit, AAWireless…) का उपयोग कर रहे हैं तो 'एडॉप्टर' चुनें; फ़ैक्टरी वायरलेस कारों के लिए 'ऑटो' रखें।"
            AppLanguage.AR -> "اختر 'محوّل خارجي' عند استخدام قطعة USB لاسلكية (Carlinkit، AAWireless…)، أو 'تلقائي' لشاشات السيارات اللاسلكية الأصلية."
            AppLanguage.PT -> "Escolha 'Adaptador' se usar um dongle USB sem fio externo (Carlinkit, AAWireless…); mantenha 'Automático' para multimídias originais."
            AppLanguage.RU -> "Выберите «Адаптер» для внешних беспроводных USB-адаптеров (Carlinkit, AAWireless…) или «Авто» для штатных беспроводных ГУ."
            AppLanguage.JA -> "社外ワイヤレスアダプター（AAWireless、Carlinkit、Ottocast 等）を使用する場合は「アダプター」、純正ワイヤレス車載機は「自動」を選択してください。"
            AppLanguage.DE -> "Wählen Sie ‚Adapter‘ bei externen USB-Wireless-Dongles (AAWireless, Carlinkit…) oder ‚Auto‘ für Werks-Kabellos-Systeme."
            AppLanguage.FR -> "Choisissez « Adaptateur » pour un boîtier sans fil USB externe (AAWireless, Carlinkit…) ou « Auto » pour les écrans sans fil d'origine."
        }

    val wirelessCompatAuto: String
        get() = when (language) {
            AppLanguage.EN -> "Auto"
            AppLanguage.VI -> "Tự động"
            AppLanguage.ZH -> "自动"
            AppLanguage.ES -> "Auto"
            AppLanguage.HI -> "ऑटो"
            AppLanguage.AR -> "تلقائي"
            AppLanguage.PT -> "Automático"
            AppLanguage.RU -> "Авто"
            AppLanguage.JA -> "自動"
            AppLanguage.DE -> "Auto"
            AppLanguage.FR -> "Auto"
        }

    val wirelessCompatBuiltIn: String
        get() = when (language) {
            AppLanguage.EN -> "Built-in Car"
            AppLanguage.VI -> "Màn zin / Tích hợp"
            AppLanguage.ZH -> "原厂车机"
            AppLanguage.ES -> "Integrado"
            AppLanguage.HI -> "इन-बिल्ट"
            AppLanguage.AR -> "شاشة مدمجة"
            AppLanguage.PT -> "Integrado"
            AppLanguage.RU -> "Штатное ГУ"
            AppLanguage.JA -> "純正内蔵"
            AppLanguage.DE -> "Werkssystem"
            AppLanguage.FR -> "Intégré"
        }

    val wirelessCompatAdapter: String
        get() = when (language) {
            AppLanguage.EN -> "USB Adapter / Dongle"
            AppLanguage.VI -> "USB Box / Adapter"
            AppLanguage.ZH -> "无线转换盒"
            AppLanguage.ES -> "Adaptador USB"
            AppLanguage.HI -> "एडॉप्टर / डोंगल"
            AppLanguage.AR -> "محوّل خارجي"
            AppLanguage.PT -> "Adaptador USB"
            AppLanguage.RU -> "USB-адаптер"
            AppLanguage.JA -> "アダプター"
            AppLanguage.DE -> "Adapter"
            AppLanguage.FR -> "Adaptateur"
        }

    val wirelessPairedCarsTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Paired Bluetooth Cars & Adapters"
            AppLanguage.VI -> "Xe & Thiết bị Bluetooth đã ghép đôi"
            AppLanguage.ZH -> "已配对蓝牙车机与转换盒"
            AppLanguage.ES -> "Coches y adaptadores Bluetooth vinculados"
            AppLanguage.HI -> "पेयर की गई ब्लूटूथ कारें व एडॉप्टर"
            AppLanguage.AR -> "السيارات والمحولات المقترنة عبر البلوتوث"
            AppLanguage.PT -> "Carros e adaptadores Bluetooth pareados"
            AppLanguage.RU -> "Сопряжённые Bluetooth-авто и адаптеры"
            AppLanguage.JA -> "ペアリング済み Bluetooth 車両・アダプター"
            AppLanguage.DE -> "Gekoppelte Bluetooth-Autos & Adapter"
            AppLanguage.FR -> "Véhicules et adaptateurs Bluetooth jumelés"
        }

    val wirelessNoPairedCarsHint: String
        get() = when (language) {
            AppLanguage.EN -> "No paired Bluetooth devices found. Pair your phone with the car's Bluetooth (or wireless adapter) in Android Bluetooth settings first, then tap Scan."
            AppLanguage.VI -> "Chưa tìm thấy thiết bị Bluetooth nào. Hãy ghép đôi Bluetooth điện thoại với màn hình xe (hoặc cục Adapter không dây) trong Cài đặt hệ thống trước, sau đó bấm Quét lại."
            AppLanguage.ZH -> "未发现已配对蓝牙车机。请先在手机蓝牙设置中与车机（或无线转换盒）配对，然后点击刷新扫描。"
            AppLanguage.ES -> "No se encontraron dispositivos Bluetooth vinculados. Vincula primero el coche o adaptador en los ajustes Bluetooth del teléfono y pulsa Escanear."
            AppLanguage.HI -> "कोई पेयर किया गया ब्लूटूथ डिवाइस नहीं मिला। पहले फ़ोन की ब्लूटूथ सेटिंग में कार या एडॉप्टर को पेयर करें, फिर स्कैन दबाएँ।"
            AppLanguage.AR -> "لم يتم العثور على أجهزة بلوتوث مقترنة. قم بإقران هاتفك ببلوتوث السيارة أو المحوّل أولاً ثم اضغط على فحص."
            AppLanguage.PT -> "Nenhum dispositivo Bluetooth pareado encontrado. Pareie o telefone com o Bluetooth do carro na configuração do Android primeiro e toque em Buscar."
            AppLanguage.RU -> "Сопряжённые устройства Bluetooth не найдены. Сначала выполните сопряжение с авто в настройках Bluetooth телефона и нажмите «Поиск»."
            AppLanguage.JA -> "ペアリング済みの Bluetooth 機器が見つかりません。先に端末の Bluetooth 設定で車両（またはアダプター）とペアリングしてから「再スキャン」をタップしてください。"
            AppLanguage.DE -> "Keine gekoppelten Bluetooth-Geräte gefunden. Koppeln Sie zuerst das Auto in den Android-Bluetooth-Einstellungen und tippen Sie auf Scannen."
            AppLanguage.FR -> "Aucun appareil Bluetooth jumelé trouvé. Jumelez d'abord le véhicule dans les paramètres Bluetooth d'Android puis appuyez sur Analyser."
        }

    val btnRefreshBluetoothCars: String
        get() = when (language) {
            AppLanguage.EN -> "Scan"
            AppLanguage.VI -> "Quét lại"
            AppLanguage.ZH -> "刷新扫描"
            AppLanguage.ES -> "Escanear"
            AppLanguage.HI -> "स्कैन करें"
            AppLanguage.AR -> "فحص"
            AppLanguage.PT -> "Buscar"
            AppLanguage.RU -> "Поиск"
            AppLanguage.JA -> "再スキャン"
            AppLanguage.DE -> "Scannen"
            AppLanguage.FR -> "Analyser"
        }

    val btnOpenBluetoothSettings: String
        get() = when (language) {
            AppLanguage.EN -> "Bluetooth Settings"
            AppLanguage.VI -> "Cài đặt Bluetooth"
            AppLanguage.ZH -> "蓝牙设置"
            AppLanguage.ES -> "Ajustes Bluetooth"
            AppLanguage.HI -> "ब्लूटूथ सेटिंग्स"
            AppLanguage.AR -> "إعدادات البلوتوث"
            AppLanguage.PT -> "Config. Bluetooth"
            AppLanguage.RU -> "Настройки BT"
            AppLanguage.JA -> "Bluetooth 設定"
            AppLanguage.DE -> "Bluetooth"
            AppLanguage.FR -> "Paramètres BT"
        }

    val btnConnectWirelessNow: String
        get() = when (language) {
            AppLanguage.EN -> "Connect"
            AppLanguage.VI -> "Kết nối"
            AppLanguage.ZH -> "连接"
            AppLanguage.ES -> "Conectar"
            AppLanguage.HI -> "कनेक्ट"
            AppLanguage.AR -> "اتصال"
            AppLanguage.PT -> "Conectar"
            AppLanguage.RU -> "Подключить"
            AppLanguage.JA -> "接続"
            AppLanguage.DE -> "Verbinden"
            AppLanguage.FR -> "Connecter"
        }

    val btnAssociateCompanion: String
        get() = when (language) {
            AppLanguage.EN -> "Auto-Start"
            AppLanguage.VI -> "Tự kết nối nền"
            AppLanguage.ZH -> "后台自启"
            AppLanguage.ES -> "Auto-inicio"
            AppLanguage.HI -> "ऑटो-स्टार्ट"
            AppLanguage.AR -> "بدء تلقائي"
            AppLanguage.PT -> "Auto-iniciar"
            AppLanguage.RU -> "Автозапуск"
            AppLanguage.JA -> "自動起動"
            AppLanguage.DE -> "Autostart"
            AppLanguage.FR -> "Auto-démarrer"
        }

    val badgeCompanionAssociated: String
        get() = when (language) {
            AppLanguage.EN -> "One-Tap Background Ready"
            AppLanguage.VI -> "Đã bật tự kết nối ngầm"
            AppLanguage.ZH -> "已启用后台无感连接"
            AppLanguage.ES -> "Auto-inicio en segundo plano"
            AppLanguage.HI -> "बैकग्राउंड ऑटो-कनेक्ट सक्रिय"
            AppLanguage.AR -> "جاهز للاتصال التلقائي بالخلفية"
            AppLanguage.PT -> "Conexão em segundo plano ativa"
            AppLanguage.RU -> "Фоновый автозапуск активен"
            AppLanguage.JA -> "バックグラウンド自動接続有効"
            AppLanguage.DE -> "Hintergrund-Autostart aktiv"
            AppLanguage.FR -> "Connexion auto en arrière-plan"
        }

    val badgeAaWirelessUuid: String
        get() = when (language) {
            AppLanguage.EN -> "Wireless AA"
            AppLanguage.VI -> "Hỗ trợ AA Không dây"
            AppLanguage.ZH -> "支持无线 AA"
            AppLanguage.ES -> "AA Inalámbrico"
            AppLanguage.HI -> "वायरलेस AA"
            AppLanguage.AR -> "يدعم AA لاسلكي"
            AppLanguage.PT -> "AA Sem Fio"
            AppLanguage.RU -> "Беспроводной AA"
            AppLanguage.JA -> "ワイヤレス AA 対応"
            AppLanguage.DE -> "Kabellos AA"
            AppLanguage.FR -> "AA Sans Fil"
        }

    val badgeBluetoothActive: String
        get() = when (language) {
            AppLanguage.EN -> "BT Connected"
            AppLanguage.VI -> "Đang nối BT"
            AppLanguage.ZH -> "蓝牙已连"
            AppLanguage.ES -> "BT Activo"
            AppLanguage.HI -> "BT कनेक्टेड"
            AppLanguage.AR -> "متصل بلوتوث"
            AppLanguage.PT -> "BT Conectado"
            AppLanguage.RU -> "BT подключён"
            AppLanguage.JA -> "BT 接続中"
            AppLanguage.DE -> "BT Verbunden"
            AppLanguage.FR -> "BT Connecté"
        }

    val wirelessAutoApproveWifiTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Auto-approve car Wi-Fi connection"
            AppLanguage.VI -> "Tự động chấp nhận hộp thoại Wi-Fi của xe"
            AppLanguage.ZH -> "自动批准车载 Wi-Fi 连接请求"
            AppLanguage.ES -> "Aprobar automáticamente el Wi-Fi del coche"
            AppLanguage.HI -> "कार के Wi-Fi कनेक्शन को स्वतः स्वीकृत करें"
            AppLanguage.AR -> "الموافقة التلقائية على شبكة Wi-Fi للسيارة"
            AppLanguage.PT -> "Aprovar Wi-Fi do carro automaticamente"
            AppLanguage.RU -> "Автоподтверждение Wi-Fi автомобиля"
            AppLanguage.JA -> "車載 Wi-Fi 接続ダイアログを自動承認"
            AppLanguage.DE -> "Auto-WLAN automatisch bestätigen"
            AppLanguage.FR -> "Approuver automatiquement le Wi-Fi de la voiture"
        }

    val wirelessAutoApproveWifiDesc: String
        get() = when (language) {
            AppLanguage.EN -> "Uses Root, Shizuku, or Local Wireless ADB to skip Android's 'Connect to device?' prompt when joining the head unit's hotspot."
            AppLanguage.VI -> "Dùng Root, Shizuku hoặc Local Wireless ADB để tự động duyệt mạng Wi-Fi nội bộ của xe mà không cần bấm xác nhận trên điện thoại."
            AppLanguage.ZH -> "使用 Root、Shizuku 或本地无线 ADB 自动跳过 Android 的“连接到设备？”弹窗提示。"
            AppLanguage.ES -> "Usa Root, Shizuku o ADB inalámbrico local para omitir el aviso de Android al conectarse al punto Wi-Fi del coche."
            AppLanguage.HI -> "हेड यूनिट के हॉटस्पॉट से जुड़ते समय Android के पॉपअप को छोड़ने के लिए Root, Shizuku या Local ADB का उपयोग करता है।"
            AppLanguage.AR -> "يستخدم Root أو Shizuku أو ADB اللاسلكي المحلي لتخطي نافذة تأكيد الاتصال بشبكة Wi-Fi الخاصة بالسيارة."
            AppLanguage.PT -> "Usa Root, Shizuku ou ADB Sem Fio Local para pular a confirmação de Wi-Fi do Android ao entrar na rede do carro."
            AppLanguage.RU -> "Использует Root, Shizuku или локальный Wireless ADB для пропуска запроса Android при подключении к Wi-Fi ГУ."
            AppLanguage.JA -> "Root / Shizuku / ローカル無線 ADB を使用して、車載 Wi-Fi 接続時の Android 確認ポップアップをスキップします。"
            AppLanguage.DE -> "Nutzt Root, Shizuku oder lokales Wireless ADB, um den Android-Dialog ‚Mit Gerät verbinden?‘ beim Auto-WLAN zu überspringen."
            AppLanguage.FR -> "Utilise Root, Shizuku ou ADB sans fil local pour ignorer l'invite de connexion Wi-Fi d'Android."
        }

    val wirelessShowOtherBluetoothDevices: String
        get() = when (language) {
            AppLanguage.EN -> "Show all paired Bluetooth devices"
            AppLanguage.VI -> "Hiện thêm các thiết bị Bluetooth khác"
            AppLanguage.ZH -> "显示所有已配对蓝牙设备"
            AppLanguage.ES -> "Mostrar todos los dispositivos Bluetooth"
            AppLanguage.HI -> "सभी पेयर किए गए ब्लूटूथ डिवाइस दिखाएँ"
            AppLanguage.AR -> "عرض جميع أجهزة البلوتوث المقترنة"
            AppLanguage.PT -> "Mostrar todos os dispositivos Bluetooth"
            AppLanguage.RU -> "Показать все устройства Bluetooth"
            AppLanguage.JA -> "すべてのペアリング済み Bluetooth 機器を表示"
            AppLanguage.DE -> "Alle gekoppelten Bluetooth-Geräte anzeigen"
            AppLanguage.FR -> "Afficher tous les appareils Bluetooth jumelés"
        }

    val certAutoUpdateTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Auto-update downloaded certificate"
            AppLanguage.VI -> "Tự động cập nhật chứng chỉ đã tải"
            AppLanguage.ZH -> "自动更新已下载证书"
            AppLanguage.ES -> "Actualizar automáticamente el certificado descargado"
            AppLanguage.HI -> "डाउनलोड किए गए प्रमाणपत्र को स्वतः अपडेट करें"
            AppLanguage.AR -> "تحديث الشهادة المنزّلة تلقائياً"
            AppLanguage.PT -> "Atualizar automaticamente o certificado baixado"
            AppLanguage.RU -> "Автообновление загруженного сертификата"
            AppLanguage.JA -> "ダウンロード済み証明書の自動更新"
            AppLanguage.DE -> "Heruntergeladenes Zertifikat automatisch aktualisieren"
            AppLanguage.FR -> "Mettre à jour automatiquement le certificat téléchargé"
        }

    val certAutoUpdateDesc: String
        get() = when (language) {
            AppLanguage.EN -> "Checks daily in the background (never while driving) for a newer Android Auto certificate before expiry."
            AppLanguage.VI -> "Kiểm tra mỗi ngày một lần khi rảnh để tự động tải chứng chỉ Android Auto mới hơn trước khi hết hạn."
            AppLanguage.ZH -> "每天在后台检查一次（连接车机时不执行），在证书过期前自动获取新证书。"
            AppLanguage.ES -> "Comprueba una vez al día en segundo plano si hay un certificado Android Auto más reciente antes de que caduque."
            AppLanguage.HI -> "समाप्ति से पहले नए Android Auto प्रमाणपत्र के लिए प्रतिदिन पृष्ठभूमि में जाँच करता है।"
            AppLanguage.AR -> "يتحقق يومياً في الخلفية من توفر شهادة Android Auto أحدث قبل انتهاء صلاحيتها."
            AppLanguage.PT -> "Verifica diariamente em segundo plano se há um certificado Android Auto mais recente antes da expiração."
            AppLanguage.RU -> "Ежедневно проверяет в фоне наличие более свежего сертификата Android Auto до истечения срока."
            AppLanguage.JA -> "1日1回バックグラウンドで確認し（接続中は実行しません）、期限切れ前に新しい証明書へ更新します。"
            AppLanguage.DE -> "Prüft einmal täglich im Hintergrund auf ein neueres Android-Auto-Zertifikat vor Ablauf."
            AppLanguage.FR -> "Vérifie une fois par jour en arrière-plan la disponibilité d'un certificat Android Auto plus récent."
        }

    val certP12DialogTitle: String
        get() = when (language) {
            AppLanguage.EN -> "PKCS#12 Password"
            AppLanguage.VI -> "Mật khẩu chứng chỉ PKCS#12"
            AppLanguage.ZH -> "PKCS#12 证书密码"
            AppLanguage.ES -> "Contraseña PKCS#12"
            AppLanguage.HI -> "PKCS#12 पासवर्ड"
            AppLanguage.AR -> "كلمة مرور PKCS#12"
            AppLanguage.PT -> "Senha PKCS#12"
            AppLanguage.RU -> "Пароль PKCS#12"
            AppLanguage.JA -> "PKCS#12 パスワード"
            AppLanguage.DE -> "PKCS#12-Passwort"
            AppLanguage.FR -> "Mot de passe PKCS#12"
        }

    val btnConfirmImport: String
        get() = when (language) {
            AppLanguage.EN -> "Import"
            AppLanguage.VI -> "Nhập"
            AppLanguage.ZH -> "导入"
            AppLanguage.ES -> "Importar"
            AppLanguage.HI -> "आयात करें"
            AppLanguage.AR -> "استيراد"
            AppLanguage.PT -> "Importar"
            AppLanguage.RU -> "Импорт"
            AppLanguage.JA -> "インポート"
            AppLanguage.DE -> "Importieren"
            AppLanguage.FR -> "Importer"
        }

    val btnCancel: String
        get() = when (language) {
            AppLanguage.EN -> "Cancel"
            AppLanguage.VI -> "Hủy"
            AppLanguage.ZH -> "取消"
            AppLanguage.ES -> "Cancelar"
            AppLanguage.HI -> "रद्द करें"
            AppLanguage.AR -> "إلغاء"
            AppLanguage.PT -> "Cancelar"
            AppLanguage.RU -> "Отмена"
            AppLanguage.JA -> "キャンセル"
            AppLanguage.DE -> "Abbrechen"
            AppLanguage.FR -> "Annuler"
        }

    fun msgPermissionsVerifiedFormat(count: Int): String = when (language) {
        AppLanguage.EN -> "$count CAR OS permissions verified."
        AppLanguage.VI -> "Đã cấp và xác minh $count quyền hệ thống cho CAR OS."
        AppLanguage.ZH -> "已验证并授予 $count 项 CAR OS 权限。"
        AppLanguage.ES -> "$count permisos de CAR OS verificados."
        AppLanguage.HI -> "$count CAR OS अनुमतियाँ सत्यापित की गईं।"
        AppLanguage.AR -> "تم التحقق من $count من أذونات CAR OS."
        AppLanguage.PT -> "$count permissões do CAR OS verificadas."
        AppLanguage.RU -> "Проверено разрешений CAR OS: $count."
        AppLanguage.JA -> "$count 件の CAR OS 権限を確認・付与しました。"
        AppLanguage.DE -> "$count CAR OS-Berechtigungen überprüft."
        AppLanguage.FR -> "$count autorisations CAR OS vérifiées."
    }

    val categoryConnectionDeduplicatedSubtitle: String
        get() = when (language) {
            AppLanguage.EN -> "Video quality, car GPS, calls & known cars"
            AppLanguage.VI -> "Chất lượng video, GPS theo xe, cuộc gọi & xe đã tin tưởng"
            AppLanguage.ZH -> "视频质量、车载 GPS、通话与已知车机"
            AppLanguage.ES -> "Calidad de vídeo, GPS del coche, llamadas y tus coches"
            AppLanguage.HI -> "वीडियो गुणवत्ता, कार GPS, कॉल और ज्ञात कारें"
            AppLanguage.AR -> "جودة الفيديو، GPS السيارة، المكالمات والسيارات المعروفة"
            AppLanguage.PT -> "Qualidade de vídeo, GPS do carro, chamadas e seus carros"
            AppLanguage.RU -> "Качество видео, GPS авто, звонки и ваши автомобили"
            AppLanguage.JA -> "映像品質、車載 GPS、通話、登録済み車両"
            AppLanguage.DE -> "Videoqualität, Fahrzeug-GPS, Anrufe & bekannte Autos"
            AppLanguage.FR -> "Qualité vidéo, GPS voiture, appels et véhicules connus"
        }

    val categoryAdvancedTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Developer, Quirks & Backup"
            AppLanguage.VI -> "Nhà phát triển, Tương thích xe & Sao lưu"
            AppLanguage.ZH -> "开发者、车机兼容与备份"
            AppLanguage.ES -> "Desarrollador, compatibilidad y copia"
            AppLanguage.HI -> "डेवलपर, संगतता और बैकअप"
            AppLanguage.AR -> "المطور، التوافق والنسخ الاحتياطي"
            AppLanguage.PT -> "Desenvolvedor, compatibilidade e backup"
            AppLanguage.RU -> "Разработчик, совместимость и резервная копия"
            AppLanguage.JA -> "開発者設定・車両互換性・バックアップ"
            AppLanguage.DE -> "Entwickler, Fahrzeug-Quirks & Backup"
            AppLanguage.FR -> "Développeur, compatibilité et sauvegarde"
        }

    val categoryAdvancedDeduplicatedSubtitle: String
        get() = when (language) {
            AppLanguage.EN -> "Head unit server, vehicle quirks, steering buttons, logs & settings backup"
            AppLanguage.VI -> "Máy chủ đầu đĩa, tinh chỉnh lỗi theo xe, gán phím vô lăng, nhật ký & sao lưu"
            AppLanguage.ZH -> "车机服务器、车型微调、方向盘按键映射、日志与配置备份"
            AppLanguage.ES -> "Servidor de unidad central, ajustes por coche, botones, registros y respaldo"
            AppLanguage.HI -> "हेड यूनिट सर्वर, वाहन सुधार, स्टीयरिंग बटन, लॉग और बैकअप"
            AppLanguage.AR -> "خادم الشاشة، إصلاحات المركبات، أزرار المقود، السجلات والنسخ الاحتياطي"
            AppLanguage.PT -> "Servidor da multimídia, ajustes do veículo, botões do volante, logs e backup"
            AppLanguage.RU -> "Сервер ГУ, настройки под авто, кнопки на руле, журналы и бэкап"
            AppLanguage.JA -> "ヘッドユニットサーバー、車種別調整、ステアリングボタン、ログ、設定バックアップ"
            AppLanguage.DE -> "Head-Unit-Server, Fahrzeuganpassungen, Lenkradtasten, Protokolle & Sicherung"
            AppLanguage.FR -> "Serveur autoradio, correctifs véhicule, boutons au volant, journaux et sauvegarde"
        }

    val btnPreviewShort: String
        get() = when (language) {
            AppLanguage.EN -> "Preview"
            AppLanguage.VI -> "Xem trước"
            AppLanguage.ZH -> "预览"
            AppLanguage.ES -> "Vista previa"
            AppLanguage.HI -> "पूर्वावलोकन"
            AppLanguage.AR -> "معاينة"
            AppLanguage.PT -> "Visualizar"
            AppLanguage.RU -> "Просмотр"
            AppLanguage.JA -> "プレビュー"
            AppLanguage.DE -> "Vorschau"
            AppLanguage.FR -> "Aperçu"
        }

    val btnGrantShort: String
        get() = when (language) {
            AppLanguage.EN -> "Grant"
            AppLanguage.VI -> "Cấp quyền"
            AppLanguage.ZH -> "授权"
            AppLanguage.ES -> "Conceder"
            AppLanguage.HI -> "अनुमति दें"
            AppLanguage.AR -> "منح"
            AppLanguage.PT -> "Conceder"
            AppLanguage.RU -> "Выдать"
            AppLanguage.JA -> "許可"
            AppLanguage.DE -> "Gewähren"
            AppLanguage.FR -> "Autoriser"
        }

    val btnFreezeShort: String
        get() = when (language) {
            AppLanguage.EN -> "Freeze"
            AppLanguage.VI -> "Đóng băng"
            AppLanguage.ZH -> "冻结"
            AppLanguage.ES -> "Congelar"
            AppLanguage.HI -> "फ़्रीज़"
            AppLanguage.AR -> "تجميد"
            AppLanguage.PT -> "Congelar"
            AppLanguage.RU -> "Заморозить"
            AppLanguage.JA -> "凍結"
            AppLanguage.DE -> "Einfrieren"
            AppLanguage.FR -> "Geler"
        }

    val btnEnableShort: String
        get() = when (language) {
            AppLanguage.EN -> "Enable"
            AppLanguage.VI -> "Bật lại"
            AppLanguage.ZH -> "启用"
            AppLanguage.ES -> "Activar"
            AppLanguage.HI -> "सक्षम करें"
            AppLanguage.AR -> "تفعيل"
            AppLanguage.PT -> "Ativar"
            AppLanguage.RU -> "Включить"
            AppLanguage.JA -> "有効化"
            AppLanguage.DE -> "Aktivieren"
            AppLanguage.FR -> "Activer"
        }

    val statusUsbActiveShort: String
        get() = when (language) {
            AppLanguage.EN -> "Active"
            AppLanguage.VI -> "Đang bật"
            AppLanguage.ZH -> "已启用"
            AppLanguage.ES -> "Activo"
            AppLanguage.HI -> "सक्रिय"
            AppLanguage.AR -> "نشط"
            AppLanguage.PT -> "Ativo"
            AppLanguage.RU -> "Активен"
            AppLanguage.JA -> "有効"
            AppLanguage.DE -> "Aktiv"
            AppLanguage.FR -> "Actif"
        }

    val statusUsbInactiveShort: String
        get() = when (language) {
            AppLanguage.EN -> "Inactive"
            AppLanguage.VI -> "Đã tắt"
            AppLanguage.ZH -> "已关闭"
            AppLanguage.ES -> "Inactivo"
            AppLanguage.HI -> "बंद"
            AppLanguage.AR -> "متوقف"
            AppLanguage.PT -> "Inativo"
            AppLanguage.RU -> "Выключен"
            AppLanguage.JA -> "無効"
            AppLanguage.DE -> "Inaktiv"
            AppLanguage.FR -> "Inactif"
        }

    val statusUsbActiveDetail: String
        get() = when (language) {
            AppLanguage.EN -> "Intercepting wired USB AOA car connection"
            AppLanguage.VI -> "Đang nhận kết nối cáp USB AOA cho CAR OS"
            AppLanguage.ZH -> "正在接管有线 USB AOA 车机连接"
            AppLanguage.ES -> "Interceptando conexión USB AOA del coche"
            AppLanguage.HI -> "वायर्ड USB AOA कार कनेक्शन सक्रिय"
            AppLanguage.AR -> "يستقبل اتصال كابل USB AOA للسيارة"
            AppLanguage.PT -> "Capturando conexão USB AOA do veículo"
            AppLanguage.RU -> "Перехват проводного USB AOA подключения"
            AppLanguage.JA -> "有線 USB AOA 車両接続を待機中"
            AppLanguage.DE -> "Übernimmt kabelgebundene USB-AOA-Verbindung"
            AppLanguage.FR -> "Interception de la liaison USB AOA du véhicule"
        }

    val statusUsbInactiveDetail: String
        get() = when (language) {
            AppLanguage.EN -> "Yielding USB connection to Google Android Auto"
            AppLanguage.VI -> "Nhường quyền nhận cáp USB cho Google Android Auto"
            AppLanguage.ZH -> "已将 USB 连接交由 Google Android Auto 处理"
            AppLanguage.ES -> "Cediendo conexión USB a Google Android Auto"
            AppLanguage.HI -> "Google Android Auto के लिए USB छोड़ा गया"
            AppLanguage.AR -> "يترك منفذ USB لصالح Google Android Auto"
            AppLanguage.PT -> "Cedendo porta USB para o Google Android Auto"
            AppLanguage.RU -> "Передача USB в управление Google Android Auto"
            AppLanguage.JA -> "Google Android Auto に USB 接続を委譲中"
            AppLanguage.DE -> "Überlässt USB-Anschluss Google Android Auto"
            AppLanguage.FR -> "Laisse la priorité USB à Google Android Auto"
        }

    val hostCustomizationCleanTitle: String
        get() = when (language) {
            AppLanguage.EN -> "CAR OS Host Customization"
            AppLanguage.VI -> "Tùy chỉnh CAR OS"
            AppLanguage.ZH -> "CAR OS 详细定制"
            AppLanguage.ES -> "Personalización de CAR OS"
            AppLanguage.HI -> "CAR OS होस्ट कस्टमाइज़ेशन"
            AppLanguage.AR -> "تخصيص مضيف CAR OS"
            AppLanguage.PT -> "Personalização do CAR OS"
            AppLanguage.RU -> "Настройка CAR OS"
            AppLanguage.JA -> "CAR OS カスタマイズ設定"
            AppLanguage.DE -> "CAR OS-Host-Anpassung"
            AppLanguage.FR -> "Personnalisation CAR OS"
        }

    val certCategoryTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Head Unit mTLS Certificate"
            AppLanguage.VI -> "Chứng chỉ xác thực xe (mTLS)"
            AppLanguage.ZH -> "车机 mTLS 认证证书"
            AppLanguage.ES -> "Certificado mTLS de la pantalla"
            AppLanguage.HI -> "हेड यूनिट mTLS प्रमाणपत्र"
            AppLanguage.AR -> "شهادة مصادقة الشاشة (mTLS)"
            AppLanguage.PT -> "Certificado mTLS da Multimídia"
            AppLanguage.RU -> "mTLS-сертификат для ГУ"
            AppLanguage.JA -> "車載機 mTLS クライアント証明書"
            AppLanguage.DE -> "Head-Unit mTLS-Zertifikat"
            AppLanguage.FR -> "Certificat mTLS de l'autoradio"
        }

    val certCategorySubtitleReady: String
        get() = when (language) {
            AppLanguage.EN -> "Google Automotive Link ready • Extract, download or manage keys"
            AppLanguage.VI -> "Đã sẵn sàng chứng chỉ Google • Trích xuất, tải mới hoặc quản lý khóa"
            AppLanguage.ZH -> "Google 官方证书已就绪 • 提取、下载或管理密钥"
            AppLanguage.ES -> "Certificado Google listo • Extraer, descargar o gestionar claves"
            AppLanguage.HI -> "Google प्रमाणपत्र तैयार • निकालें, डाउनलोड या प्रबंधित करें"
            AppLanguage.AR -> "شهادة Google جاهزة • استخراج أو تنزيل أو إدارة المفاتيح"
            AppLanguage.PT -> "Certificado Google pronto • Extrair, baixar ou gerenciar chaves"
            AppLanguage.RU -> "Сертификат Google готов • Извлечение, загрузка и управление"
            AppLanguage.JA -> "Google 証明書準備完了 • 抽出・ダウンロード・鍵の管理"
            AppLanguage.DE -> "Google-Zertifikat bereit • Extrahieren, laden oder verwalten"
            AppLanguage.FR -> "Certificat Google prêt • Extraire, télécharger ou gérer les clés"
        }

    val certCategorySubtitleMissing: String
        get() = when (language) {
            AppLanguage.EN -> "Self-signed only • Extract from AA, download or import APK/PEM"
            AppLanguage.VI -> "Chưa có chứng chỉ Google • Trích xuất từ AA, tải mới hoặc nhập APK/PEM"
            AppLanguage.ZH -> "仅自签名证书 • 从已安装 AA 提取、下载或导入 APK/PEM"
            AppLanguage.ES -> "Solo autofirmado • Extraer de AA, descargar o importar APK/PEM"
            AppLanguage.HI -> "केवल सेल्फ़-साइन्ड • AA से निकालें, डाउनलोड या APK/PEM आयात करें"
            AppLanguage.AR -> "ذاتية التوقيع فقط • استخراج من AA أو تنزيل أو استيراد APK/PEM"
            AppLanguage.PT -> "Apenas autoassinado • Extrair do AA, baixar ou importar APK/PEM"
            AppLanguage.RU -> "Только самоподписанный • Извлечь из AA, скачать или импорт APK/PEM"
            AppLanguage.JA -> "自己署名のみ • AA から抽出・ダウンロード・APK/PEM インポート"
            AppLanguage.DE -> "Nur selbstsigniert • Aus AA extrahieren, laden oder APK/PEM importieren"
            AppLanguage.FR -> "Auto-signé uniquement • Extraire d'AA, télécharger ou importer APK/PEM"
        }

    val navCarOs: String
        get() = when (language) {
            AppLanguage.EN -> "Car OS"
            AppLanguage.VI -> "Car OS"
            AppLanguage.ZH -> "Car OS"
            AppLanguage.ES -> "Car OS"
            AppLanguage.HI -> "Car OS"
            AppLanguage.AR -> "Car OS"
            AppLanguage.PT -> "Car OS"
            AppLanguage.RU -> "Car OS"
            AppLanguage.JA -> "Car OS"
            AppLanguage.DE -> "Car OS"
            AppLanguage.FR -> "Car OS"
        }

    val splitShortcutsRowTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Split-Screen Pair Shortcuts"
            AppLanguage.VI -> "Shortcut chia đôi màn hình (1 chạm)"
            AppLanguage.ZH -> "一键分屏应用组合快捷方式"
            AppLanguage.ES -> "Accesos directos de pantalla dividida"
            AppLanguage.HI -> "स्प्लिट-स्क्रीन ऐप जोड़ी शॉर्टकट"
            AppLanguage.AR -> "اختصارات تقسيم الشاشة بلمسة واحدة"
            AppLanguage.PT -> "Atalhos de tela dividida (1 toque)"
            AppLanguage.RU -> "Ярлыки пар разделённого экрана"
            AppLanguage.JA -> "ワンタップ画面分割ショートカット"
            AppLanguage.DE -> "Split-Screen-Paar-Kurzbefehle"
            AppLanguage.FR -> "Raccourcis d'écran partagé (1 appui)"
        }

    val splitShortcutsRowDesc: String
        get() = when (language) {
            AppLanguage.EN -> "Create 1-tap shortcuts to launch 2 apps side by side (includes Google Maps + YouTube sample)"
            AppLanguage.VI -> "Tạo shortcut mở nhanh 2 ứng dụng song song chỉ với 1 lần bấm (có sẵn mẫu Google Maps + YouTube)"
            AppLanguage.ZH -> "创建一键同时开启 2 个应用的分屏快捷方式（内置 Google 地图 + YouTube 示例）"
            AppLanguage.ES -> "Crea accesos directos para abrir 2 apps en paralelo con 1 toque (incluye ejemplo Google Maps + YouTube)"
            AppLanguage.HI -> "एक टैप में 2 ऐप्स साथ खोलने के लिए शॉर्टकट बनाएँ (Google Maps + YouTube नमूना शामिल)"
            AppLanguage.AR -> "أنشئ اختصارات لفتح تطبيقين جنباً إلى جنب بلمسة واحدة (يتضمن نموذج Google Maps + YouTube)"
            AppLanguage.PT -> "Crie atalhos para abrir 2 apps lado a lado com 1 toque (inclui exemplo Google Maps + YouTube)"
            AppLanguage.RU -> "Создавайте ярлыки для запуска 2 приложений рядом в 1 касание (включая пример Google Карты + YouTube)"
            AppLanguage.JA -> "1タップで2つのアプリを同時に分割起動するショートカットを作成（Google マップ + YouTube サンプル付き）"
            AppLanguage.DE -> "Kurzbefehle erstellen, um 2 Apps mit 1 Tippen nebeneinander zu öffnen (inkl. Google Maps + YouTube Beispiel)"
            AppLanguage.FR -> "Créez des raccourcis pour ouvrir 2 apps côte à côte en 1 appui (inclut l'exemple Google Maps + YouTube)"
        }

    val btnManageShort: String
        get() = when (language) {
            AppLanguage.EN -> "Manage"
            AppLanguage.VI -> "Thiết lập"
            AppLanguage.ZH -> "管理"
            AppLanguage.ES -> "Gestionar"
            AppLanguage.HI -> "प्रबंधित करें"
            AppLanguage.AR -> "إدارة"
            AppLanguage.PT -> "Gerenciar"
            AppLanguage.RU -> "Настроить"
            AppLanguage.JA -> "管理"
            AppLanguage.DE -> "Verwalten"
            AppLanguage.FR -> "Gérer"
        }

    val stopAudioOnDisconnectTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Stop all audio apps when car disconnects"
            AppLanguage.VI -> "Tự động tắt/dừng mọi ứng dụng phát âm thanh khi ngắt kết nối xe"
            AppLanguage.ZH -> "断开车机连接时自动停止所有音频播放应用"
            AppLanguage.ES -> "Detener todas las apps de audio al desconectar el coche"
            AppLanguage.HI -> "कार डिस्कनेक्ट होने पर सभी ऑडियो ऐप्स बंद/रोकें"
            AppLanguage.AR -> "إيقاف جميع تطبيقات الصوت تلقائياً عند قطع الاتصال بالسيارة"
            AppLanguage.PT -> "Parar todos os apps de áudio ao desconectar o carro"
            AppLanguage.RU -> "Останавливать все аудиоприложения при отключении от авто"
            AppLanguage.JA -> "車両切断時にすべての音声再生アプリを自動停止"
            AppLanguage.DE -> "Alle Audio-Apps beim Trennen des Fahrzeugs automatisch stoppen"
            AppLanguage.FR -> "Arrêter toutes les applications audio à la déconnexion du véhicule"
        }

    val stopAudioOnDisconnectDesc: String
        get() = when (language) {
            AppLanguage.EN -> "Automatically stops or pauses music, video, podcast, and standalone phone apps playing audio as soon as the car disconnects so sound never keeps playing on your phone."
            AppLanguage.VI -> "Tự động dừng hoặc tắt ngay nhạc, video, podcast và mọi ứng dụng đang phát âm thanh ngay khi rút cáp hoặc ngắt kết nối xe, tránh phát tiếp ra loa điện thoại."
            AppLanguage.ZH -> "拔出数据线或断开车机连接时，立即停止或暂停正在播放音乐、视频、播客的所有应用，避免手机扬声器继续外放。"
            AppLanguage.ES -> "Detiene o pausa automáticamente la música, vídeos, podcasts y cualquier app que reproduzca audio al desconectarse del coche para que no siga sonando en el teléfono."
            AppLanguage.HI -> "कार से कनेक्शन टूटते ही संगीत, वीडियो, पॉडकास्ट और ऑडियो चलाने वाले सभी ऐप्स को तुरंत रोक देता है ताकि फ़ोन के स्पीकर पर आवाज़ चालू न रहे।"
            AppLanguage.AR -> "يوقف تلقائياً الموسيقى والفيديو والبودكاست وأي تطبيق يشغّل صوتاً فور انقطاع الاتصال بالسيارة لمنع استمرار الصوت عبر سماعة الهاتف."
            AppLanguage.PT -> "Para ou pausa automaticamente músicas, vídeos, podcasts e qualquer app reproduzindo áudio assim que o carro desconecta, evitando som no alto-falante do celular."
            AppLanguage.RU -> "Автоматически останавливает музыку, видео, подкасты и любые приложения со звуком сразу после отключения от автомобиля, чтобы звук не продолжался из динамика телефона."
            AppLanguage.JA -> "車両との接続が切れた瞬間に音楽・動画・ポッドキャストなど音声を再生中のすべてのアプリを停止し、スマホ本体から音が出続けるのを防ぎます。"
            AppLanguage.DE -> "Stoppt oder pausiert automatisch Musik, Videos, Podcasts und alle Apps mit aktiver Audiowiedergabe beim Trennen vom Auto, damit nichts über den Telefonlautsprecher weiterläuft."
            AppLanguage.FR -> "Arrête ou met en pause automatiquement la musique, les vidéos, les podcasts et toute application diffusant du son dès la déconnexion de la voiture."
        }

    val floatingBubbleToggleTitle: String
        get() = when (language) {
            AppLanguage.EN -> "Floating Bubble Mode on Home"
            AppLanguage.VI -> "Chế độ bong bóng nổi trên CAR OS"
            AppLanguage.ZH -> "返回桌面时显示悬浮气泡"
            AppLanguage.ES -> "Modo de burbuja flotante al pulsar Inicio"
            AppLanguage.HI -> "होम दबाने पर फ़्लोटिंग बबल मोड"
            AppLanguage.AR -> "وضع الفقاعة العائمة عند الضغط على الرئيسية"
            AppLanguage.PT -> "Modo de bolha flutuante ao tocar em Início"
            AppLanguage.RU -> "Режим плавающего пузырька по кнопке Домой"
            AppLanguage.JA -> "ホーム押下時にフローティングバブルを表示"
            AppLanguage.DE -> "Schwebeblasen-Modus per Home-Taste"
            AppLanguage.FR -> "Mode bulle flottante via le bouton Accueil"
        }

    val floatingBubbleToggleDesc: String
        get() = when (language) {
            AppLanguage.EN -> "When you open an app that supports floating bubbles on CAR OS and press the Home button on the Dock, keeps its compact floating bubble over the Dashboard and other apps."
            AppLanguage.VI -> "Khi mở ứng dụng hỗ trợ chế độ cửa sổ/bong bóng nổi trên CAR OS rồi nhấn nút Home trên thanh Dock, bong bóng sẽ nổi gọn trên màn hình chính và các ứng dụng khác."
            AppLanguage.ZH -> "在 CAR OS 中先打开支持悬浮气泡的应用，再点击底部导航栏的“主页”按钮时，自动将其精简悬浮球保留在桌面与其他应用上方。"
            AppLanguage.ES -> "Al abrir una aplicación compatible con burbuja flotante en CAR OS y pulsar el botón Inicio en el Dock, mantiene su burbuja compacta flotando sobre el panel y otras aplicaciones."
            AppLanguage.HI -> "CAR OS पर फ़्लोटिंग बबल का समर्थन करने वाले ऐप को खोलने के बाद डॉक पर होम बटन दबाने पर उसका कॉम्पैक्ट बबल डैशबोर्ड और अन्य ऐप्स के ऊपर तैरता रहता है।"
            AppLanguage.AR -> "عند فتح تطبيق يدعم الفقاعة العائمة على CAR OS ثم الضغط على زر الصفحة الرئيسية في الشريط، تبقى الفقاعة المصغرة طافية فوق اللوحة والتطبيقات الأخرى."
            AppLanguage.PT -> "Ao abrir um aplicativo compatível com modo de bolha flutuante no CAR OS e tocar no botão Início no Dock, mantém a bolha compacta flutuando sobre o painel e outros aplicativos."
            AppLanguage.RU -> "Если открыть приложение с поддержкой плавающего окна в CAR OS и нажать кнопку «Домой» в доке, компактный плавающий пузырёк остаётся поверх главного экрана и других приложений."
            AppLanguage.JA -> "CAR OS でフローティングバブル対応アプリを開いた後に Dock のホームボタンを押すと、コンパクトなバブルをダッシュボードや他のアプリの上に表示し続けます。"
            AppLanguage.DE -> "Wenn Sie eine App mit Schwebeblasen-Modus auf CAR OS öffnen und die Home-Taste im Dock drücken, bleibt die kompakte Blase über dem Dashboard und anderen Apps sichtbar."
            AppLanguage.FR -> "Lorsque vous ouvrez une application prenant en charge les bulles flottantes sur CAR OS puis appuyez sur le bouton Accueil du Dock, sa bulle compacte reste affichée par-dessus les autres applications."
        }

    val vpnDetectedBypassReadyTitle: String
        get() = when (language) {
            AppLanguage.EN -> "VPN Active • Privileged Car Wi-Fi Bypass Ready"
            AppLanguage.VI -> "VPN đang bật • Đã sẵn sàng cầu nối đi xuyên VPN"
            AppLanguage.ZH -> "VPN 已开启 • 特权车载 Wi-Fi 穿透已就绪"
            AppLanguage.ES -> "VPN activa • Puente privilegiado Wi-Fi del coche listo"
            AppLanguage.HI -> "VPN सक्रिय • विशेष कार Wi-Fi बायपास तैयार"
            AppLanguage.AR -> "شبكة VPN نشطة • جسر تجاوز Wi-Fi للسيارة جاهز"
            AppLanguage.PT -> "VPN ativa • Ponte privilegiada Wi-Fi do carro pronta"
            AppLanguage.RU -> "VPN включён • Привилегированный обход для Wi-Fi авто готов"
            AppLanguage.JA -> "VPN 有効 • 特権車載 Wi-Fi バイパス準備完了"
            AppLanguage.DE -> "VPN aktiv • Privilegierter Auto-WLAN-Bypass bereit"
            AppLanguage.FR -> "VPN actif • Contournement privilégié Wi-Fi auto prêt"
        }

    val vpnDetectedBypassReadyDesc: String
        get() = when (language) {
            AppLanguage.EN -> "AAMaKer will automatically bind the car's Wi-Fi socket via Shizuku / Root / Local ADB so CAR OS works seamlessly without turning off your VPN."
            AppLanguage.VI -> "AAMaKer sẽ tự động mở kết nối Wi-Fi xe qua tiến trình Shizuku / Root / Local ADB để chạy CAR OS bình thường mà không cần tắt VPN."
            AppLanguage.ZH -> "AAMaKer 将通过 Shizuku / Root / 本地无线 ADB 自动绑定车载 Wi-Fi 套接字，无需关闭 VPN 即可流畅运行 CAR OS。"
            AppLanguage.ES -> "AAMaKer vinculará automáticamente el Wi-Fi del coche mediante Shizuku / Root / ADB local para que CAR OS funcione sin apagar tu VPN."
            AppLanguage.HI -> "AAMaKer आपके VPN को बंद किए बिना Shizuku / Root / Local ADB के माध्यम से कार के Wi-Fi सॉकेट को स्वतः जोड़ेगा।"
            AppLanguage.AR -> "سيقوم AAMaKer تلقائياً بربط اتصال Wi-Fi للسيارة عبر Shizuku أو Root أو ADB المحلي لتشغيل CAR OS دون إيقاف VPN."
            AppLanguage.PT -> "O AAMaKer vinculará automaticamente o Wi-Fi do carro via Shizuku / Root / ADB local para que o CAR OS funcione sem desligar sua VPN."
            AppLanguage.RU -> "AAMaKer автоматически привяжет сокет Wi-Fi автомобиля через Shizuku / Root / Local ADB, чтобы CAR OS работал без отключения VPN."
            AppLanguage.JA -> "Shizuku / Root / ローカル無線 ADB 経由で車載 Wi-Fi ソケットを自動接続するため、VPN をオンにしたまま CAR OS を利用できます。"
            AppLanguage.DE -> "AAMaKer bindet das Auto-WLAN automatisch über Shizuku / Root / Local ADB, sodass CAR OS ohne Ausschalten des VPN funktioniert."
            AppLanguage.FR -> "AAMaKer liera automatiquement le Wi-Fi du véhicule via Shizuku / Root / ADB local pour utiliser CAR OS sans couper votre VPN."
        }

    val vpnDetectedActionNeededTitle: String
        get() = when (language) {
            AppLanguage.EN -> "VPN Active • May Block Wireless CAR OS"
            AppLanguage.VI -> "Đang bật VPN • Có thể chặn kết nối CAR OS Không dây"
            AppLanguage.ZH -> "VPN 已开启 • 可能拦截无线 CAR OS 连接"
            AppLanguage.ES -> "VPN activa • Puede bloquear CAR OS inalámbrico"
            AppLanguage.HI -> "VPN सक्रिय • वायरलेस CAR OS को रोक सकता है"
            AppLanguage.AR -> "شبكة VPN نشطة • قد تحظر اتصال CAR OS اللاسلكي"
            AppLanguage.PT -> "VPN ativa • Pode bloquear o CAR OS sem fio"
            AppLanguage.RU -> "VPN включён • Может блокировать беспроводной CAR OS"
            AppLanguage.JA -> "VPN 有効 • ワイヤレス CAR OS がブロックされる可能性"
            AppLanguage.DE -> "VPN aktiv • Kann kabelloses CAR OS blockieren"
            AppLanguage.FR -> "VPN actif • Peut bloquer CAR OS sans fil"
        }

    val vpnDetectedActionNeededDesc: String
        get() = when (language) {
            AppLanguage.EN -> "Android VPNs block apps from reaching the car's local Wi-Fi hotspot unless excluded. Add AAMaKer to your VPN app's Split Tunneling (excluded apps), enable Shizuku / Local ADB, or use a USB cable."
            AppLanguage.VI -> "VPN trên Android chặn ứng dụng truy cập mạng Wi-Fi nội bộ của màn hình xe. Hãy thêm AAMaKer vào danh sách loại trừ (Split Tunneling) trong app VPN, bật Shizuku / Local ADB, hoặc cắm cáp USB."
            AppLanguage.ZH -> "Android VPN 默认阻止应用访问车载局域网热点。请将 AAMaKer 加入 VPN 应用的分应用代理排除列表（Split Tunneling）、启用 Shizuku / 本地 ADB，或使用 USB 数据线。"
            AppLanguage.ES -> "Las VPN de Android bloquean el acceso al Wi-Fi local del coche. Añade AAMaKer a las apps excluidas (Split Tunneling) en tu VPN, activa Shizuku / ADB local o usa cable USB."
            AppLanguage.HI -> "Android VPN कार के लोकल Wi-Fi को ब्लॉक कर देते हैं। अपने VPN ऐप में AAMaKer को Split Tunneling (बहिष्कृत ऐप्स) में जोड़ें, Shizuku / Local ADB चालू करें, या USB केबल का उपयोग करें।"
            AppLanguage.AR -> "تحظر تطبيقات VPN في أندرويد الوصول إلى شبكة Wi-Fi المحلية للسيارة. أضف AAMaKer إلى التطبيقات المستثناة (Split Tunneling) في تطبيق VPN، أو فعّل Shizuku / ADB المحلي، أو استخدم كابل USB."
            AppLanguage.PT -> "As VPNs no Android bloqueiam o acesso ao Wi-Fi local do carro. Adicione o AAMaKer aos apps excluídos (Split Tunneling) na sua VPN, ative Shizuku / ADB local ou use cabo USB."
            AppLanguage.RU -> "VPN в Android блокирует доступ к локальной сети Wi-Fi автомобиля. Добавьте AAMaKer в исключения VPN (раздельное туннелирование), включите Shizuku / Local ADB или подключитесь по USB."
            AppLanguage.JA -> "Android の VPN は車載ローカル Wi-Fi への接続を遮断します。VPN アプリのスプリットトンネリング（除外アプリ）に AAMaKer を追加するか、Shizuku / ローカル ADB を有効化、または USB ケーブルをご利用ください。"
            AppLanguage.DE -> "Android-VPNs blockieren den Zugriff auf das lokale Auto-WLAN. Fügen Sie AAMaKer in Ihrer VPN-App zu Split-Tunneling (Ausnahmen) hinzu, aktivieren Sie Shizuku / Local ADB oder nutzen Sie USB."
            AppLanguage.FR -> "Les VPN Android bloquent l'accès au Wi-Fi local de la voiture. Ajoutez AAMaKer aux applications exclues (Split Tunneling) de votre VPN, activez Shizuku / ADB local ou utilisez un câble USB."
        }

    val btnOpenVpnSettings: String
        get() = when (language) {
            AppLanguage.EN -> "VPN Settings"
            AppLanguage.VI -> "Cài đặt VPN"
            AppLanguage.ZH -> "VPN 设置"
            AppLanguage.ES -> "Ajustes VPN"
            AppLanguage.HI -> "VPN सेटिंग्स"
            AppLanguage.AR -> "إعدادات VPN"
            AppLanguage.PT -> "Config. VPN"
            AppLanguage.RU -> "Настройки VPN"
            AppLanguage.JA -> "VPN 設定"
            AppLanguage.DE -> "VPN-Optionen"
            AppLanguage.FR -> "Paramètres VPN"
        }
}

object AareLocalization {
    fun of(language: AppLanguage): AareIntegrationStrings = when (language) {
        AppLanguage.EN -> AareIntegrationStrings(
            language = AppLanguage.EN,
            menuTitle = "Car Connection Mode (Android Auto / CAR OS)",
            menuSubtitle = "Switch between Google Android Auto and built-in CAR OS over wired USB",
            screenTitle = "Car Connection & CAR OS",
            screenSubtitle = "Choose Google Android Auto or replace it completely with the built-in open-source CAR OS host.",

            modeSectionTitle = "1. Car Connection Mode",
            modeGoogleAaTitle = "Google Android Auto (Standard Host)",
            modeGoogleAaDesc = "Uses Google Android Auto for car connection while running AAMaKer Car Stage, AnyAuto, and patched apps.",
            modeAareOsTitle = "CAR OS (Replace Android Auto)",
            modeAareOsDesc = "Full open-source Android Auto replacement over wired USB: Launcher, CarAppService templates, Media3, notifications & minimalist auto-hide bar.",
            modeAareDirectStageTitle = "CAR OS Direct Stage (100% Full-Screen)",
            modeAareDirectStageDesc = "Uses CAR OS's wired USB & mTLS engine to project Car Stage split-screen directly across 100% of the head unit with native multi-touch.",

            statusCardTitle = "Connection & Conflict Status",
            statusUsbInterceptLabel = "CAR OS Wired USB Receiver",
            statusUsbActive = "Active (Intercepting USB AOA)",
            statusUsbInactive = "Off (Yielding to Google AA)",
            statusGearheadLabel = "Google Android Auto Package",
            statusGearheadEnabled = "Enabled",
            statusGearheadDisabled = "Frozen / Disabled",
            statusGearheadMissing = "Not Installed",
            statusProjectionLabel = "CAR OS Session Status",

            autoFreezeTitle = "Auto-freeze Google Android Auto in CAR OS mode",
            autoFreezeDesc = "Uses Root / Shizuku / Local ADB to temporarily disable gearhead so it won't steal the USB connection, and re-enables it when switching back.",
            btnFreezeGearhead = "Freeze Google AA",
            btnUnfreezeGearhead = "Enable Google AA",
            btnOpenGearheadInfo = "System App Info",

            wiredPriorityBadge = "Wired USB (AOA) Prioritized",
            wirelessToggleTitle = "Also allow Wireless CAR OS (Bluetooth + Wi-Fi)",
            wirelessToggleDesc = "Keep off to prioritize stable wired USB connection first; turn on when ready for wireless handoff.",
            allPhoneAppsToggleTitle = "Bring all phone apps onto CAR OS Launcher",
            allPhoneAppsToggleDesc = "Automatically displays every installed phone app (including non-Android Auto apps like YouTube, browsers, Zalo, maps & games) on the car screen via Shizuku, Root, or Local Wireless ADB.",
            allowDrivingToggleTitle = "Allow phone apps while driving",
            allowDrivingToggleDesc = "Bypasses parked-only restrictions so non-Android Auto apps and keyboards remain interactive while moving.",
            splitScreenToggleTitle = "Dual-App Split Screen on CAR OS",
            splitScreenToggleDesc = "Run 2 apps side by side simultaneously using the Split button on the pinned Dock or by long-pressing any app icon.",

            certSectionTitle = "2. Head Unit mTLS Certificate",
            certSectionHint = "Factory head units require a Google Automotive Link certificate during the TLS 1.2 handshake. Extract it directly from installed Android Auto, download the latest valid key, or import an APK/PEM.",
            certGoogleReady = "Google Automotive Link Certificate Ready",
            certSelfSignedOnly = "Self-Signed Only (Factory cars need Google cert)",
            certValidUntilFormat = "Valid until %1\$s",
            certExpiredTag = "EXPIRED",
            btnExtractFromGearhead = "Extract from Installed AA",
            btnDownloadOnlineCert = "Download Latest Certificate",
            btnImportCertOrApk = "Import AA APK / PEM",
            btnRemoveCert = "Remove",

            actionsSectionTitle = "3. CAR OS Host Customization & Preview",
            btnOpenAareSettings = "Open Full CAR OS Settings",
            btnPreviewCarScreen = "Preview CAR OS Screen",
            btnGrantPermissionsShizuku = "Grant CAR OS Permissions (Shizuku)",

            msgExtractSuccess = "Successfully extracted mTLS certificate: %1\$s",
            msgDownloadSuccess = "Downloaded & verified mTLS certificate: %1\$s",
            msgImportSuccess = "Imported mTLS certificate: %1\$s",
            msgOperationFailedFormat = "Operation failed: %1\$s",
            msgModeSwitched = "Car connection mode updated."
        )

        AppLanguage.VI -> AareIntegrationStrings(
            language = AppLanguage.VI,
            menuTitle = "Chế độ kết nối xe (Android Auto / CAR OS)",
            menuSubtitle = "Chuyển đổi giữa Google Android Auto và hệ điều hành CAR OS thay thế qua cáp USB",
            screenTitle = "Kết nối Xe & CAR OS",
            screenSubtitle = "Chủ động dùng Google Android Auto hoặc thay thế hoàn toàn bằng nhân CAR OS mã nguồn mở tích hợp sẵn.",

            modeSectionTitle = "1. Chọn chế độ kết nối với xe",
            modeGoogleAaTitle = "Google Android Auto (Chế độ tiêu chuẩn)",
            modeGoogleAaDesc = "Dùng Google Android Auto để kết nối xe, chạy song song Car Stage chia đôi màn hình, AnyAuto và các ứng dụng đã patch.",
            modeAareOsTitle = "CAR OS (Thay thế hoàn toàn Android Auto)",
            modeAareOsDesc = "Thay thế Android Auto qua cáp USB: Đầy đủ Launcher, ứng dụng CarAppService, nhạc Media3, thông báo và thanh điều hướng tự ẩn tối giản.",
            modeAareDirectStageTitle = "CAR OS Direct Stage (100% Toàn màn hình)",
            modeAareDirectStageDesc = "Dùng giao thức USB & mTLS của CAR OS nối thẳng vào Car Stage toàn màn hình 100% (không thanh Dock, hỗ trợ cảm ứng đa điểm gốc).",

            statusCardTitle = "Trạng thái kết nối & Xung đột USB",
            statusUsbInterceptLabel = "Bộ nhận cáp USB AOA của CAR OS",
            statusUsbActive = "Đang bật (Nhận kết nối xe)",
            statusUsbInactive = "Đã tắt (Nhường cho Google AA)",
            statusGearheadLabel = "Gói Google Android Auto",
            statusGearheadEnabled = "Đang hoạt động",
            statusGearheadDisabled = "Đã đóng băng tạm thời",
            statusGearheadMissing = "Chưa cài đặt",
            statusProjectionLabel = "Trạng thái phiên CAR OS",

            autoFreezeTitle = "Tự động đóng băng Google AA khi bật CAR OS",
            autoFreezeDesc = "Dùng Root / Shizuku / Local ADB tạm tắt gearhead để tránh tranh chấp cáp USB, và tự bật lại ngay khi bạn chuyển về Google Android Auto.",
            btnFreezeGearhead = "Đóng băng Google AA",
            btnUnfreezeGearhead = "Bật lại Google AA",
            btnOpenGearheadInfo = "Mở Cài đặt Gói",

            wiredPriorityBadge = "Ưu tiên kết nối Có dây (USB AOA)",
            wirelessToggleTitle = "Bật thêm kết nối CAR OS Không dây (Bluetooth + Wi-Fi)",
            wirelessToggleDesc = "Mặc định tắt để ưu tiên độ ổn định qua cáp USB trước; bật lên khi bạn muốn tự động kết nối không dây.",
            allPhoneAppsToggleTitle = "Đưa toàn bộ ứng dụng điện thoại lên CAR OS",
            allPhoneAppsToggleDesc = "Tự động hiển thị và mở mọi ứng dụng trên điện thoại (kể cả app không hỗ trợ Android Auto như YouTube, trình duyệt, Zalo, bản đồ, game…) qua Shizuku, Root hoặc Local Wireless ADB.",
            allowDrivingToggleTitle = "Cho phép dùng mọi ứng dụng khi xe di chuyển",
            allowDrivingToggleDesc = "Bỏ giới hạn đỗ xe để các ứng dụng điện thoại thông thường và bàn phím không bị tạm dừng khi xe lăn bánh.",
            splitScreenToggleTitle = "Chia đôi màn hình dùng song song 2 ứng dụng",
            splitScreenToggleDesc = "Chạy đồng thời 2 ứng dụng cạnh nhau qua nút Chia màn hình trên thanh Dock cố định hoặc nhấn giữ biểu tượng ứng dụng (hỗ trợ kéo tỷ lệ 1/3 - 1/2 - 2/3 và đổi vị trí 2 khung).",

            certSectionTitle = "2. Chứng chỉ xác thực xe (mTLS Certificate)",
            certSectionHint = "Màn hình zin theo xe kiểm tra chứng chỉ Google Automotive Link khi bắt tay TLS 1.2. Hãy trích xuất trực tiếp từ Android Auto trên máy, tải bản mới nhất hoặc nhập từ file APK/PEM.",
            certGoogleReady = "Đã có chứng chỉ Google Automotive Link hợp lệ",
            certSelfSignedOnly = "Chỉ có chứng chỉ tự ký (Xe hãng cần trích xuất/tải chứng chỉ)",
            certValidUntilFormat = "Hạn đến %1\$s",
            certExpiredTag = "HẾT HẠN",
            btnExtractFromGearhead = "Trích xuất từ AA trên máy",
            btnDownloadOnlineCert = "Tải chứng chỉ mới nhất",
            btnImportCertOrApk = "Nhập từ APK AA / PEM",
            btnRemoveCert = "Xóa",

            actionsSectionTitle = "3. Tùy chỉnh nâng cao & Xem trước CAR OS",
            btnOpenAareSettings = "Mở Cài đặt chi tiết CAR OS",
            btnPreviewCarScreen = "Xem trước giao diện xe",
            btnGrantPermissionsShizuku = "Cấp nhanh quyền CAR OS (Shizuku)",

            msgExtractSuccess = "Đã trích xuất thành công chứng chỉ mTLS: %1\$s",
            msgDownloadSuccess = "Đã tải và xác minh chứng chỉ mTLS: %1\$s",
            msgImportSuccess = "Đã nhập chứng chỉ mTLS: %1\$s",
            msgOperationFailedFormat = "Thao tác thất bại: %1\$s",
            msgModeSwitched = "Đã cập nhật chế độ kết nối xe."
        )

        AppLanguage.ZH -> AareIntegrationStrings(
            language = AppLanguage.ZH,
            menuTitle = "车机连接模式 (Android Auto / CAR OS)",
            menuSubtitle = "在 Google Android Auto 与内置有线 CAR OS 车机系统之间切换",
            screenTitle = "车机连接与 CAR OS",
            screenSubtitle = "可主动选择 Google Android Auto，或使用内置开源 CAR OS 引擎完全替代它。",

            modeSectionTitle = "1. 选择车机连接模式",
            modeGoogleAaTitle = "Google Android Auto（标准宿主模式）",
            modeGoogleAaDesc = "使用 Google Android Auto 连接车机，同时运行 AAMaKer Car Stage 分屏、AnyAuto 与修补应用。",
            modeAareOsTitle = "CAR OS（完全替代 Android Auto）",
            modeAareOsDesc = "通过 USB 有线完全替代 Android Auto：提供完整启动器、CarAppService 模板、Media3 音乐、通知与极简自动隐藏导航栏。",
            modeAareDirectStageTitle = "CAR OS Direct Stage（100% 全屏直连）",
            modeAareDirectStageDesc = "使用 CAR OS 的 USB 与 mTLS 协议直接驱动 100% 全屏 Car Stage 分屏与原生多点触控。",

            statusCardTitle = "连接与 USB 冲突状态",
            statusUsbInterceptLabel = "CAR OS 有线 USB 接收器",
            statusUsbActive = "已启用（接管 USB AOA）",
            statusUsbInactive = "已关闭（交由 Google AA）",
            statusGearheadLabel = "Google Android Auto 应用包",
            statusGearheadEnabled = "已启用",
            statusGearheadDisabled = "已冻结 / 已停用",
            statusGearheadMissing = "未安装",
            statusProjectionLabel = "CAR OS 会话状态",

            autoFreezeTitle = "启用 CAR OS 时自动冻结 Google Android Auto",
            autoFreezeDesc = "通过 Root / Shizuku / 本地 ADB 临时停用 gearhead 以避免抢占 USB 连接，切回标准模式时自动恢复。",
            btnFreezeGearhead = "冻结 Google AA",
            btnUnfreezeGearhead = "启用 Google AA",
            btnOpenGearheadInfo = "系统应用信息",

            wiredPriorityBadge = "有线 USB (AOA) 优先模式",
            wirelessToggleTitle = "同时开启无线 CAR OS 连接 (蓝牙 + Wi-Fi)",
            wirelessToggleDesc = "默认关闭以优先保证有线 USB 稳定连接；需要无线自动连接时可开启。",
            allPhoneAppsToggleTitle = "将手机全部应用显示到 CAR OS 启动器",
            allPhoneAppsToggleDesc = "通过 Shizuku、Root 或本地无线 ADB 自动在车机上列出并运行所有手机应用（包括不支持 Android Auto 的视频、浏览器、社交与地图应用）。",
            allowDrivingToggleTitle = "允许行车期间使用手机应用",
            allowDrivingToggleDesc = "解除驻车限制，使普通手机应用和键盘在行驶途中也不会被暂停。",
            splitScreenToggleTitle = "CAR OS 双应用分屏同时运行",
            splitScreenToggleDesc = "点击固定导航栏上的分屏按钮或长按应用图标，即可在车机上左右并排同时运行 2 个应用。",

            certSectionTitle = "2. 车机 mTLS 认证证书",
            certSectionHint = "原厂车机在 TLS 1.2 握手时需要验证 Google Automotive Link 证书。可从本机已安装的 Android Auto 直接提取、在线下载最新证书或导入 APK/PEM。",
            certGoogleReady = "Google Automotive Link 证书已就绪",
            certSelfSignedOnly = "仅自签名证书（原厂车机需提取或下载官方证书）",
            certValidUntilFormat = "有效期至 %1\$s",
            certExpiredTag = "已过期",
            btnExtractFromGearhead = "从已安装 AA 提取",
            btnDownloadOnlineCert = "下载最新证书",
            btnImportCertOrApk = "导入 AA APK / PEM",
            btnRemoveCert = "移除",

            actionsSectionTitle = "3. CAR OS 详细设置与车机预览",
            btnOpenAareSettings = "打开完整 CAR OS 设置",
            btnPreviewCarScreen = "预览车机界面",
            btnGrantPermissionsShizuku = "一键授予 CAR OS 权限 (Shizuku)",

            msgExtractSuccess = "已成功提取 mTLS 证书：%1\$s",
            msgDownloadSuccess = "已下载并验证 mTLS 证书：%1\$s",
            msgImportSuccess = "已导入 mTLS 证书：%1\$s",
            msgOperationFailedFormat = "操作失败：%1\$s",
            msgModeSwitched = "车机连接模式已更新。"
        )

        AppLanguage.ES -> AareIntegrationStrings(
            language = AppLanguage.ES,
            menuTitle = "Modo de conexión al coche (Android Auto / CAR OS)",
            menuSubtitle = "Alternar entre Google Android Auto y el sistema integrado CAR OS por USB",
            screenTitle = "Conexión al Coche y CAR OS",
            screenSubtitle = "Elige Google Android Auto o reemplázalo por completo con el host abierto CAR OS integrado.",

            modeSectionTitle = "1. Modo de conexión al vehículo",
            modeGoogleAaTitle = "Google Android Auto (Host estándar)",
            modeGoogleAaDesc = "Usa Google Android Auto para conectar al coche ejecutando Car Stage, AnyAuto y apps parcheadas.",
            modeAareOsTitle = "CAR OS (Reemplazar Android Auto)",
            modeAareOsDesc = "Reemplazo completo por cable USB: Lanzador, plantillas CarAppService, Media3, notificaciones y barra minimalista auto-ocultable.",
            modeAareDirectStageTitle = "CAR OS Direct Stage (100% Pantalla completa)",
            modeAareDirectStageDesc = "Conecta el motor USB/mTLS de CAR OS directo a Car Stage ocupando el 100% de la pantalla con multitáctil nativo.",

            statusCardTitle = "Estado de conexión y conflicto USB",
            statusUsbInterceptLabel = "Receptor USB AOA de CAR OS",
            statusUsbActive = "Activo (Interceptando USB)",
            statusUsbInactive = "Inactivo (Cediendo a Google AA)",
            statusGearheadLabel = "Paquete Google Android Auto",
            statusGearheadEnabled = "Habilitado",
            statusGearheadDisabled = "Congelado / Deshabilitado",
            statusGearheadMissing = "No instalado",
            statusProjectionLabel = "Estado de sesión CAR OS",

            autoFreezeTitle = "Congelar Google Android Auto al usar CAR OS",
            autoFreezeDesc = "Usa Root / Shizuku / ADB local para desactivar temporalmente gearhead y evitar conflictos USB, reactivándolo al volver.",
            btnFreezeGearhead = "Congelar Google AA",
            btnUnfreezeGearhead = "Activar Google AA",
            btnOpenGearheadInfo = "Info de la aplicación",

            wiredPriorityBadge = "Prioridad por cable USB (AOA)",
            wirelessToggleTitle = "Permitir también CAR OS inalámbrico (Bluetooth + Wi-Fi)",
            wirelessToggleDesc = "Desactivado por defecto para priorizar la estabilidad por cable USB.",
            allPhoneAppsToggleTitle = "Llevar todas las apps del teléfono a CAR OS",
            allPhoneAppsToggleDesc = "Muestra y ejecuta automáticamente todas las apps instaladas del teléfono (incluidas las no compatibles con Android Auto) mediante Shizuku, Root o ADB inalámbrico local.",
            allowDrivingToggleTitle = "Permitir usar apps del teléfono en movimiento",
            allowDrivingToggleDesc = "Omite la restricción de estacionamiento para que las apps del teléfono sigan activas al conducir.",
            splitScreenToggleTitle = "Pantalla dividida (2 apps en paralelo)",
            splitScreenToggleDesc = "Ejecuta 2 aplicaciones simultáneamente mediante el botón de pantalla dividida en el Dock fijo o manteniendo pulsado cualquier icono.",

            certSectionTitle = "2. Certificado mTLS de la pantalla",
            certSectionHint = "Las pantallas de fábrica exigen un certificado de Google Automotive Link en TLS 1.2. Extráelo de Android Auto instalado, descárgalo o importa un APK/PEM.",
            certGoogleReady = "Certificado Google Automotive Link listo",
            certSelfSignedOnly = "Solo autofirmado (Coches de serie requieren certificado Google)",
            certValidUntilFormat = "Válido hasta %1\$s",
            certExpiredTag = "CADUCADO",
            btnExtractFromGearhead = "Extraer de AA instalado",
            btnDownloadOnlineCert = "Descargar último certificado",
            btnImportCertOrApk = "Importar APK AA / PEM",
            btnRemoveCert = "Eliminar",

            actionsSectionTitle = "3. Ajustes avanzados y vista previa CAR OS",
            btnOpenAareSettings = "Abrir ajustes completos de CAR OS",
            btnPreviewCarScreen = "Vista previa de pantalla del coche",
            btnGrantPermissionsShizuku = "Conceder permisos CAR OS (Shizuku)",

            msgExtractSuccess = "Certificado mTLS extraído: %1\$s",
            msgDownloadSuccess = "Certificado mTLS descargado: %1\$s",
            msgImportSuccess = "Certificado mTLS importado: %1\$s",
            msgOperationFailedFormat = "Error: %1\$s",
            msgModeSwitched = "Modo de conexión actualizado."
        )

        AppLanguage.HI -> AareIntegrationStrings(
            language = AppLanguage.HI,
            menuTitle = "कार कनेक्शन मोड (Android Auto / CAR OS)",
            menuSubtitle = "वायर्ड USB पर Google Android Auto और इन-बिल्ट CAR OS के बीच स्विच करें",
            screenTitle = "कार कनेक्शन और CAR OS",
            screenSubtitle = "Google Android Auto चुनें या इसे इन-बिल्ट ओपन-सोर्स CAR OS होस्ट से पूरी तरह बदलें।",

            modeSectionTitle = "1. कार कनेक्शन मोड चुनें",
            modeGoogleAaTitle = "Google Android Auto (मानक होस्ट)",
            modeGoogleAaDesc = "कार कनेक्शन के लिए Google Android Auto का उपयोग करता है और साथ में Car Stage व पैच किए गए ऐप्स चलाता है।",
            modeAareOsTitle = "CAR OS (Android Auto का विकल्प)",
            modeAareOsDesc = "वायर्ड USB पर पूर्ण विकल्प: लॉन्चर, CarAppService टेम्पलेट, Media3 संगीत, सूचनाएँ और स्वतः छिपने वाला मिनिमलिस्ट बार।",
            modeAareDirectStageTitle = "CAR OS Direct Stage (100% फ़ुल-स्क्रीन)",
            modeAareDirectStageDesc = "नेटिव मल्टी-टच के साथ 100% कार स्क्रीन पर सीधे Car Stage स्प्लिट-स्क्रीन प्रोजेक्ट करता है।",

            statusCardTitle = "कनेक्शन और USB स्थिति",
            statusUsbInterceptLabel = "CAR OS वायर्ड USB रिसीवर",
            statusUsbActive = "सक्रिय (USB AOA चालू)",
            statusUsbInactive = "बंद (Google AA सक्रिय)",
            statusGearheadLabel = "Google Android Auto पैकेज",
            statusGearheadEnabled = "सक्षम",
            statusGearheadDisabled = "फ़्रीज़ / अक्षम",
            statusGearheadMissing = "इंस्टॉल नहीं है",
            statusProjectionLabel = "CAR OS सत्र स्थिति",

            autoFreezeTitle = "CAR OS मोड में Google Android Auto को स्वतः फ़्रीज़ करें",
            autoFreezeDesc = "USB टकराव रोकने के लिए Root / Shizuku / Local ADB द्वारा gearhead को अस्थायी रूप से अक्षम करता है और वापस लौटने पर सक्षम करता है।",
            btnFreezeGearhead = "Google AA फ़्रीज़ करें",
            btnUnfreezeGearhead = "Google AA सक्षम करें",
            btnOpenGearheadInfo = "ऐप जानकारी खोलें",

            wiredPriorityBadge = "वायर्ड USB (AOA) प्राथमिकता",
            wirelessToggleTitle = "वायरलेस CAR OS भी चालू करें (Bluetooth + Wi-Fi)",
            wirelessToggleDesc = "स्थिर USB कनेक्शन को प्राथमिकता देने के लिए डिफ़ॉल्ट रूप से बंद रखा गया है।",
            allPhoneAppsToggleTitle = "फ़ोन के सभी ऐप्स CAR OS लॉन्चर पर दिखाएँ",
            allPhoneAppsToggleDesc = "Shizuku, Root या Local Wireless ADB के माध्यम से बिना Android Auto समर्थन वाले ऐप्स सहित फ़ोन के सभी इंस्टॉल किए गए ऐप्स को कार स्क्रीन पर चलाता है।",
            allowDrivingToggleTitle = "ड्राइविंग के दौरान फ़ोन ऐप्स की अनुमति दें",
            allowDrivingToggleDesc = "पार्किंग प्रतिबंध हटाता है ताकि वाहन चलते समय भी फ़ोन ऐप्स और कीबोर्ड चालू रहें।",
            splitScreenToggleTitle = "CAR OS पर दो ऐप्स स्प्लिट-स्क्रीन",
            splitScreenToggleDesc = "पिन किए गए डॉक पर स्प्लिट बटन दबाकर या किसी भी ऐप आइकन को देर तक दबाकर एक साथ 2 ऐप्स समानांतर चलाएँ।",

            certSectionTitle = "2. हेड यूनिट mTLS प्रमाणपत्र",
            certSectionHint = "फ़ैक्टरी कार स्क्रीन को TLS 1.2 हैंडशेक में Google Automotive Link प्रमाणपत्र चाहिए। इसे इंस्टॉल किए गए AA से निकालें, डाउनलोड करें या APK/PEM आयात करें।",
            certGoogleReady = "Google Automotive Link प्रमाणपत्र तैयार है",
            certSelfSignedOnly = "केवल सेल्फ़-साइन्ड (फ़ैक्टरी कारों हेतु Google प्रमाणपत्र आवश्यक)",
            certValidUntilFormat = "%1\$s तक मान्य",
            certExpiredTag = "समाप्त",
            btnExtractFromGearhead = "इंस्टॉल किए गए AA से निकालें",
            btnDownloadOnlineCert = "नवीनतम प्रमाणपत्र डाउनलोड करें",
            btnImportCertOrApk = "AA APK / PEM आयात करें",
            btnRemoveCert = "हटाएँ",

            actionsSectionTitle = "3. CAR OS सेटिंग्स और पूर्वावलोकन",
            btnOpenAareSettings = "पूर्ण CAR OS सेटिंग्स खोलें",
            btnPreviewCarScreen = "कार स्क्रीन पूर्वावलोकन",
            btnGrantPermissionsShizuku = "CAR OS अनुमतियाँ दें (Shizuku)",

            msgExtractSuccess = "mTLS प्रमाणपत्र सफलतापूर्वक निकाला गया: %1\$s",
            msgDownloadSuccess = "mTLS प्रमाणपत्र डाउनलोड किया गया: %1\$s",
            msgImportSuccess = "mTLS प्रमाणपत्र आयात किया गया: %1\$s",
            msgOperationFailedFormat = "विफल: %1\$s",
            msgModeSwitched = "कार कनेक्शन मोड अपडेट किया गया।"
        )

        AppLanguage.AR -> AareIntegrationStrings(
            language = AppLanguage.AR,
            menuTitle = "وضع الاتصال بالسيارة (Android Auto / CAR OS)",
            menuSubtitle = "التبديل بين Google Android Auto ونظام CAR OS المدمج عبر كابل USB",
            screenTitle = "اتصال السيارة ونظام CAR OS",
            screenSubtitle = "اختر Google Android Auto أو استبدله بالكامل بمحرك CAR OS مفتوح المصدر المدمج.",

            modeSectionTitle = "1. وضع الاتصال بالسيارة",
            modeGoogleAaTitle = "Google Android Auto (المضيف القياسي)",
            modeGoogleAaDesc = "يستخدم Google Android Auto للاتصال بالسيارة مع تشغيل Car Stage والتطبيقات المعدلة.",
            modeAareOsTitle = "نظام CAR OS (بديل Android Auto)",
            modeAareOsDesc = "بديل كامل عبر USB: مشغل تطبيقات، قوالب CarAppService، وسائط Media3، إشعارات وشريط جانبي مصغر يختفي تلقائياً.",
            modeAareDirectStageTitle = "CAR OS Direct Stage (ملء الشاشة 100%)",
            modeAareDirectStageDesc = "يربط محرك USB/mTLS مباشرة بواجهة Car Stage على كامل شاشة السيارة مع لمس متعدد أصلي.",

            statusCardTitle = "حالة الاتصال وتعارض USB",
            statusUsbInterceptLabel = "مستقبل USB السلكي لـ CAR OS",
            statusUsbActive = "نشط (يستقبل اتصال USB)",
            statusUsbInactive = "متوقف (مخصص لـ Google AA)",
            statusGearheadLabel = "حزمة Google Android Auto",
            statusGearheadEnabled = "مفعّل",
            statusGearheadDisabled = "مجمّد / معطّل",
            statusGearheadMissing = "غير مثبّت",
            statusProjectionLabel = "حالة جلسة CAR OS",

            autoFreezeTitle = "تجميد Google Android Auto تلقائياً في وضع CAR OS",
            autoFreezeDesc = "يستخدم Root أو Shizuku أو ADB المحلي لتعطيل gearhead مؤقتاً لمنع تعارض USB وإعادة تفعيله عند العودة.",
            btnFreezeGearhead = "تجميد Google AA",
            btnUnfreezeGearhead = "تفعيل Google AA",
            btnOpenGearheadInfo = "معلومات التطبيق",

            wiredPriorityBadge = "أولوية الاتصال السلكي USB (AOA)",
            wirelessToggleTitle = "السماح أيضاً باتصال CAR OS اللاسلكي (Bluetooth + Wi-Fi)",
            wirelessToggleDesc = "متوقف افتراضياً لإعطاء الأولوية لاستقرار كابل USB أولاً.",
            allPhoneAppsToggleTitle = "عرض جميع تطبيقات الهاتف في مشغل CAR OS",
            allPhoneAppsToggleDesc = "يعرض ويشغّل تلقائياً جميع تطبيقات الهاتف المثبّتة (بما في ذلك التطبيقات غير الداعمة لـ Android Auto) عبر Shizuku أو Root أو ADB اللاسلكي المحلي.",
            allowDrivingToggleTitle = "السماح باستخدام تطبيقات الهاتف أثناء القيادة",
            allowDrivingToggleDesc = "يتجاوز قيود التوقف حتى تستمر تطبيقات الهاتف ولوحة المفاتيح بالعمل أثناء الحركة.",
            splitScreenToggleTitle = "تقسيم الشاشة لتشغيل تطبيقين معاً",
            splitScreenToggleDesc = "تشغيل تطبيقين جنباً إلى جنب في نفس الوقت عبر زر تقسيم الشاشة في الشريط المثبّت أو بالضغط المطوّل على أيقونة أي تطبيق.",

            certSectionTitle = "2. شهادة مصادقة الشاشة (mTLS)",
            certSectionHint = "تتطلب شاشات السيارات الأصلية شهادة Google Automotive Link أثناء مصافحة TLS 1.2. استخرجها مباشرة من Android Auto المثبت أو نزّل أحدث شهادة أو استورد APK/PEM.",
            certGoogleReady = "شهادة Google Automotive Link جاهزة",
            certSelfSignedOnly = "شهادة ذاتية التوقيع فقط (شاشات الوكالة تتطلب شهادة Google)",
            certValidUntilFormat = "صالحة حتى %1\$s",
            certExpiredTag = "منتهية",
            btnExtractFromGearhead = "استخراج من AA المثبّت",
            btnDownloadOnlineCert = "تنزيل أحدث شهادة",
            btnImportCertOrApk = "استيراد APK AA / PEM",
            btnRemoveCert = "إزالة",

            actionsSectionTitle = "3. إعدادات ومعاينة CAR OS",
            btnOpenAareSettings = "فتح إعدادات CAR OS الكاملة",
            btnPreviewCarScreen = "معاينة شاشة السيارة",
            btnGrantPermissionsShizuku = "منح أذونات CAR OS (Shizuku)",

            msgExtractSuccess = "تم استخراج شهادة mTLS بنجاح: %1\$s",
            msgDownloadSuccess = "تم تنزيل شهادة mTLS والتحقق منها: %1\$s",
            msgImportSuccess = "تم استيراد شهادة mTLS: %1\$s",
            msgOperationFailedFormat = "فشلت العملية: %1\$s",
            msgModeSwitched = "تم تحديث وضع الاتصال بالسيارة."
        )

        AppLanguage.PT -> AareIntegrationStrings(
            language = AppLanguage.PT,
            menuTitle = "Modo de Conexão ao Carro (Android Auto / CAR OS)",
            menuSubtitle = "Alternar entre o Google Android Auto e o sistema CAR OS integrado via USB",
            screenTitle = "Conexão Automotiva e CAR OS",
            screenSubtitle = "Escolha o Google Android Auto ou substitua-o totalmente pelo host aberto CAR OS integrado.",

            modeSectionTitle = "1. Modo de Conexão ao Veículo",
            modeGoogleAaTitle = "Google Android Auto (Host Padrão)",
            modeGoogleAaDesc = "Usa o Google Android Auto para conectar ao veículo mantendo o Car Stage, AnyAuto e apps modificados.",
            modeAareOsTitle = "CAR OS (Substituir Android Auto)",
            modeAareOsDesc = "Substituto completo via cabo USB: Launcher, templates CarAppService, mídia Media3, notificações e barra minimalista com ocultação automática.",
            modeAareDirectStageTitle = "CAR OS Direct Stage (100% Tela Cheia)",
            modeAareDirectStageDesc = "Conecta o motor USB/mTLS do CAR OS direto ao Car Stage em 100% da multimídia com multitoque nativo.",

            statusCardTitle = "Status de Conexão e Conflito USB",
            statusUsbInterceptLabel = "Receptor USB AOA do CAR OS",
            statusUsbActive = "Ativo (Capturando USB)",
            statusUsbInactive = "Inativo (Cedendo ao Google AA)",
            statusGearheadLabel = "Pacote Google Android Auto",
            statusGearheadEnabled = "Ativado",
            statusGearheadDisabled = "Congelado / Desativado",
            statusGearheadMissing = "Não instalado",
            statusProjectionLabel = "Status da Sessão CAR OS",

            autoFreezeTitle = "Congelar Google Android Auto automaticamente no modo CAR OS",
            autoFreezeDesc = "Usa Root / Shizuku / ADB local para desativar temporariamente o gearhead evitando conflito USB, reativando-o ao voltar.",
            btnFreezeGearhead = "Congelar Google AA",
            btnUnfreezeGearhead = "Ativar Google AA",
            btnOpenGearheadInfo = "Info do Aplicativo",

            wiredPriorityBadge = "Prioridade via Cabo USB (AOA)",
            wirelessToggleTitle = "Permitir também CAR OS Sem Fio (Bluetooth + Wi-Fi)",
            wirelessToggleDesc = "Desativado por padrão para priorizar a conexão estável por cabo USB primeiro.",
            allPhoneAppsToggleTitle = "Levar todos os apps do celular para o CAR OS",
            allPhoneAppsToggleDesc = "Exibe e executa automaticamente todos os aplicativos instalados no celular (incluindo apps sem suporte ao Android Auto) via Shizuku, Root ou ADB Sem Fio Local.",
            allowDrivingToggleTitle = "Permitir apps do celular em movimento",
            allowDrivingToggleDesc = "Ignora a restrição de estacionamento para manter os apps do celular e o teclado ativos ao dirigir.",
            splitScreenToggleTitle = "Tela Dividida (2 apps simultâneos)",
            splitScreenToggleDesc = "Use 2 aplicativos lado a lado ao mesmo tempo pelo botão de dividir tela no Dock fixo ou segurando o ícone do aplicativo.",

            certSectionTitle = "2. Certificado mTLS da Multimídia",
            certSectionHint = "Centrais originais exigem certificado Google Automotive Link no handshake TLS 1.2. Extraia direto do Android Auto instalado, baixe o mais recente ou importe APK/PEM.",
            certGoogleReady = "Certificado Google Automotive Link Pronto",
            certSelfSignedOnly = "Apenas autoassinado (Carros originais exigem cert. Google)",
            certValidUntilFormat = "Válido até %1\$s",
            certExpiredTag = "EXPIRADO",
            btnExtractFromGearhead = "Extrair do AA instalado",
            btnDownloadOnlineCert = "Baixar último certificado",
            btnImportCertOrApk = "Importar APK AA / PEM",
            btnRemoveCert = "Remover",

            actionsSectionTitle = "3. Ajustes Avançados e Prévia do CAR OS",
            btnOpenAareSettings = "Abrir Configurações Completas do CAR OS",
            btnPreviewCarScreen = "Pré-visualizar Tela do Carro",
            btnGrantPermissionsShizuku = "Conceder Permissões CAR OS (Shizuku)",

            msgExtractSuccess = "Certificado mTLS extraído: %1\$s",
            msgDownloadSuccess = "Certificado mTLS baixado: %1\$s",
            msgImportSuccess = "Certificado mTLS importado: %1\$s",
            msgOperationFailedFormat = "Falha na operação: %1\$s",
            msgModeSwitched = "Modo de conexão atualizado."
        )

        AppLanguage.RU -> AareIntegrationStrings(
            language = AppLanguage.RU,
            menuTitle = "Режим подключения к авто (Android Auto / CAR OS)",
            menuSubtitle = "Переключение между Google Android Auto и встроенной ОС CAR OS по USB",
            screenTitle = "Подключение к авто и CAR OS",
            screenSubtitle = "Выберите Google Android Auto или полностью замените его встроенным открытым хостом CAR OS.",

            modeSectionTitle = "1. Режим подключения к автомобилю",
            modeGoogleAaTitle = "Google Android Auto (Стандартный хост)",
            modeGoogleAaDesc = "Использует Google Android Auto для связи с авто вместе с Car Stage, AnyAuto и пропатченными приложениями.",
            modeAareOsTitle = "CAR OS (Замена Android Auto)",
            modeAareOsDesc = "Полная замена Android Auto по USB: лаунчер, шаблоны CarAppService, музыка Media3, уведомления и минималистичная автоскрываемая панель.",
            modeAareDirectStageTitle = "CAR OS Direct Stage (100% Полный экран)",
            modeAareDirectStageDesc = "Напрямую выводит разделенный экран Car Stage через USB/mTLS движок CAR OS на 100% экрана магнитолы с мультитачем.",

            statusCardTitle = "Статус подключения и USB",
            statusUsbInterceptLabel = "Проводной USB-приёмник CAR OS",
            statusUsbActive = "Активен (перехват USB AOA)",
            statusUsbInactive = "Выключен (работает Google AA)",
            statusGearheadLabel = "Пакет Google Android Auto",
            statusGearheadEnabled = "Включён",
            statusGearheadDisabled = "Заморожен / Отключён",
            statusGearheadMissing = "Не установлен",
            statusProjectionLabel = "Статус сессии CAR OS",

            autoFreezeTitle = "Автозаморозка Google Android Auto в режиме CAR OS",
            autoFreezeDesc = "Временно отключает gearhead через Root / Shizuku / Local ADB для устранения конфликта USB и включает обратно при возврате.",
            btnFreezeGearhead = "Заморозить Google AA",
            btnUnfreezeGearhead = "Включить Google AA",
            btnOpenGearheadInfo = "О приложении",

            wiredPriorityBadge = "Приоритет проводного USB (AOA)",
            wirelessToggleTitle = "Разрешить беспроводной CAR OS (Bluetooth + Wi-Fi)",
            wirelessToggleDesc = "По умолчанию выключено для приоритета стабильного подключения по кабелю USB.",
            allPhoneAppsToggleTitle = "Вывести все приложения телефона в CAR OS",
            allPhoneAppsToggleDesc = "Автоматически отображает и запускает все установленные приложения телефона (включая приложения без поддержки Android Auto) через Shizuku, Root или локальный Wireless ADB.",
            allowDrivingToggleTitle = "Разрешить приложения телефона в движении",
            allowDrivingToggleDesc = "Снимает ограничение парковки, чтобы обычные приложения и клавиатура работали во время движения.",
            splitScreenToggleTitle = "Разделённый экран (2 приложения параллельно)",
            splitScreenToggleDesc = "Запускайте 2 приложения одновременно рядом через кнопку разделения на закреплённой панели Dock или долгим нажатием на иконку.",

            certSectionTitle = "2. mTLS-сертификат для головного устройства",
            certSectionHint = "Штатные ГУ требуют сертификат Google Automotive Link при рукопожатии TLS 1.2. Извлеките его из установленного Android Auto, скачайте онлайн или импортируйте APK/PEM.",
            certGoogleReady = "Сертификат Google Automotive Link готов",
            certSelfSignedOnly = "Только самоподписанный (штатным ГУ нужен сертификат Google)",
            certValidUntilFormat = "Действителен до %1\$s",
            certExpiredTag = "ИСТЁК",
            btnExtractFromGearhead = "Извлечь из установленного AA",
            btnDownloadOnlineCert = "Скачать свежий сертификат",
            btnImportCertOrApk = "Импорт APK AA / PEM",
            btnRemoveCert = "Удалить",

            actionsSectionTitle = "3. Настройки и предпросмотр CAR OS",
            btnOpenAareSettings = "Открыть полные настройки CAR OS",
            btnPreviewCarScreen = "Предпросмотр экрана авто",
            btnGrantPermissionsShizuku = "Выдать разрешения CAR OS (Shizuku)",

            msgExtractSuccess = "Сертификат mTLS извлечён: %1\$s",
            msgDownloadSuccess = "Сертификат mTLS загружен: %1\$s",
            msgImportSuccess = "Сертификат mTLS импортирован: %1\$s",
            msgOperationFailedFormat = "Ошибка: %1\$s",
            msgModeSwitched = "Режим подключения к автомобилю обновлён."
        )

        AppLanguage.JA -> AareIntegrationStrings(
            language = AppLanguage.JA,
            menuTitle = "車両接続モード (Android Auto / CAR OS)",
            menuSubtitle = "Google Android Auto と内蔵 CAR OS（有線 USB 優先）を切り替え",
            screenTitle = "車両接続と CAR OS",
            screenSubtitle = "Google Android Auto を使用するか、内蔵のオープンソース CAR OS ホストで完全に置き換えるかを選択できます。",

            modeSectionTitle = "1. 車両接続モード",
            modeGoogleAaTitle = "Google Android Auto（標準ホスト）",
            modeGoogleAaDesc = "Google Android Auto で車両に接続し、Car Stage やパッチ済みアプリを実行します。",
            modeAareOsTitle = "CAR OS（Android Auto を代替）",
            modeAareOsDesc = "有線 USB で Android Auto を完全代替：ランチャー、CarAppService テンプレート、Media3、通知、自動非表示ミニマルバーを搭載。",
            modeAareDirectStageTitle = "CAR OS Direct Stage（100% フルスクリーン）",
            modeAareDirectStageDesc = "CAR OS の USB/mTLS エンジンから Car Stage 画面分割を直接 100% 全画面出力（ネイティブマルチタッチ対応）。",

            statusCardTitle = "接続と USB 競合ステータス",
            statusUsbInterceptLabel = "CAR OS 有線 USB レシーバー",
            statusUsbActive = "有効（USB AOA 待機中）",
            statusUsbInactive = "無効（Google AA 優先）",
            statusGearheadLabel = "Google Android Auto パッケージ",
            statusGearheadEnabled = "有効",
            statusGearheadDisabled = "凍結 / 無効化済み",
            statusGearheadMissing = "未インストール",
            statusProjectionLabel = "CAR OS セッション状態",

            autoFreezeTitle = "CAR OS モード時に Google Android Auto を自動凍結",
            autoFreezeDesc = "Root / Shizuku / ローカル ADB で gearhead を一時無効化して USB 競合を防ぎ、標準モードへ戻すと自動で再有効化します。",
            btnFreezeGearhead = "Google AA を凍結",
            btnUnfreezeGearhead = "Google AA を有効化",
            btnOpenGearheadInfo = "アプリ情報",

            wiredPriorityBadge = "有線 USB (AOA) 優先モード",
            wirelessToggleTitle = "ワイヤレス CAR OS も許可 (Bluetooth + Wi-Fi)",
            wirelessToggleDesc = "有線 USB の安定性を優先するため既定ではオフです。必要に応じてオンにしてください。",
            allPhoneAppsToggleTitle = "スマホの全アプリを CAR OS ランチャーに表示",
            allPhoneAppsToggleDesc = "Android Auto 非対応アプリ（動画、ブラウザ、SNS、地図など）を含むスマホの全アプリを Shizuku / Root / ローカル無線 ADB 経由で車載画面に表示・起動します。",
            allowDrivingToggleTitle = "走行中のスマホアプリ操作を許可",
            allowDrivingToggleDesc = "停車制限を解除し、走行中もスマホアプリやキーボードが一時停止しないようにします。",
            splitScreenToggleTitle = "2画面分割（2つのアプリを同時使用）",
            splitScreenToggleDesc = "固定Dockの画面分割ボタン、またはアプリアイコンの長押しで2つのアプリを並べて同時実行します。",

            certSectionTitle = "2. 車載機 mTLS クライアント証明書",
            certSectionHint = "純正ナビは TLS 1.2 ハンドシェイクで Google Automotive Link 証明書を検証します。インストール済み AA からの直接抽出、最新証明書のダウンロード、または APK/PEM のインポートが可能です。",
            certGoogleReady = "Google Automotive Link 証明書 準備完了",
            certSelfSignedOnly = "自己署名のみ（純正ナビには Google 証明書が必要）",
            certValidUntilFormat = "有効期限: %1\$s",
            certExpiredTag = "期限切れ",
            btnExtractFromGearhead = "インストール済み AA から抽出",
            btnDownloadOnlineCert = "最新証明書をダウンロード",
            btnImportCertOrApk = "AA APK / PEM をインポート",
            btnRemoveCert = "削除",

            actionsSectionTitle = "3. CAR OS 詳細設定とプレビュー",
            btnOpenAareSettings = "CAR OS 詳細設定を開く",
            btnPreviewCarScreen = "車載画面をプレビュー",
            btnGrantPermissionsShizuku = "CAR OS 権限を一括付与 (Shizuku)",

            msgExtractSuccess = "mTLS 証明書を抽出しました: %1\$s",
            msgDownloadSuccess = "mTLS 証明書を取得しました: %1\$s",
            msgImportSuccess = "mTLS 証明書をインポートしました: %1\$s",
            msgOperationFailedFormat = "エラー: %1\$s",
            msgModeSwitched = "車両接続モードを更新しました。"
        )

        AppLanguage.DE -> AareIntegrationStrings(
            language = AppLanguage.DE,
            menuTitle = "Fahrzeug-Verbindungsmodus (Android Auto / CAR OS)",
            menuSubtitle = "Zwischen Google Android Auto und integriertem CAR OS per USB wechseln",
            screenTitle = "Fahrzeugverbindung & CAR OS",
            screenSubtitle = "Google Android Auto aktiv nutzen oder vollständig durch den integrierten Open-Source-Host CAR OS ersetzen.",

            modeSectionTitle = "1. Verbindungsmodus wählen",
            modeGoogleAaTitle = "Google Android Auto (Standard-Host)",
            modeGoogleAaDesc = "Nutzt Google Android Auto für die Verbindung zusammen mit Car Stage, AnyAuto und gepatchten Apps.",
            modeAareOsTitle = "CAR OS (Android Auto ersetzen)",
            modeAareOsDesc = "Vollständiger USB-Ersatz: Launcher, CarAppService-Templates, Media3, Benachrichtigungen und minimalistische, automatisch ausblendende Leiste.",
            modeAareDirectStageTitle = "CAR OS Direct Stage (100% Vollbild)",
            modeAareDirectStageDesc = "Leitet die CAR OS-USB/mTLS-Engine mit nativem Multi-Touch zu 100% im Vollbild direkt an Car Stage weiter.",

            statusCardTitle = "Verbindungs- & USB-Status",
            statusUsbInterceptLabel = "CAR OS USB-AOA-Empfänger",
            statusUsbActive = "Aktiv (USB-Übernahme)",
            statusUsbInactive = "Inaktiv (Google AA aktiv)",
            statusGearheadLabel = "Google Android Auto Paket",
            statusGearheadEnabled = "Aktiviert",
            statusGearheadDisabled = "Eingefroren / Deaktiviert",
            statusGearheadMissing = "Nicht installiert",
            statusProjectionLabel = "CAR OS-Sitzungsstatus",

            autoFreezeTitle = "Google Android Auto im CAR OS-Modus automatisch einfrieren",
            autoFreezeDesc = "Deaktiviert gearhead temporär per Root / Shizuku / Local ADB gegen USB-Konflikte und aktiviert es beim Zurückwechseln wieder.",
            btnFreezeGearhead = "Google AA einfrieren",
            btnUnfreezeGearhead = "Google AA aktivieren",
            btnOpenGearheadInfo = "App-Info öffnen",

            wiredPriorityBadge = "USB-Kabelverbindung (AOA) priorisiert",
            wirelessToggleTitle = "Kabelloses CAR OS ebenfalls erlauben (Bluetooth + Wi-Fi)",
            wirelessToggleDesc = "Standardmäßig aus, um zuerst eine stabile USB-Kabelverbindung zu priorisieren.",
            allPhoneAppsToggleTitle = "Alle Telefon-Apps im CAR OS-Launcher anzeigen",
            allPhoneAppsToggleDesc = "Zeigt automatisch alle installierten Telefon-Apps (auch Apps ohne Android-Auto-Unterstützung) über Shizuku, Root oder lokales Wireless ADB auf dem Autobildschirm an.",
            allowDrivingToggleTitle = "Telefon-Apps während der Fahrt erlauben",
            allowDrivingToggleDesc = "Hebt die Parkbeschränkung auf, damit Telefon-Apps und Tastatur während der Fahrt nutzbar bleiben.",
            splitScreenToggleTitle = "Geteilter Bildschirm (2 Apps parallel)",
            splitScreenToggleDesc = "Führen Sie 2 Apps gleichzeitig nebeneinander über die Split-Taste im fixierten Dock oder per langem Drücken auf ein App-Symbol aus.",

            certSectionTitle = "2. Head-Unit mTLS-Zertifikat",
            certSectionHint = "Werks-Head-Units prüfen beim TLS-1.2-Handshake das Google Automotive Link Zertifikat. Direkt aus installiertem Android Auto extrahieren, herunterladen oder APK/PEM importieren.",
            certGoogleReady = "Google Automotive Link Zertifikat bereit",
            certSelfSignedOnly = "Nur selbstsigniert (Werksradios benötigen Google-Zertifikat)",
            certValidUntilFormat = "Gültig bis %1\$s",
            certExpiredTag = "ABGELAUFEN",
            btnExtractFromGearhead = "Aus installiertem AA extrahieren",
            btnDownloadOnlineCert = "Neuestes Zertifikat laden",
            btnImportCertOrApk = "AA APK / PEM importieren",
            btnRemoveCert = "Entfernen",

            actionsSectionTitle = "3. CAR OS-Einstellungen & Vorschau",
            btnOpenAareSettings = "Vollständige CAR OS-Einstellungen öffnen",
            btnPreviewCarScreen = "Fahrzeugbildschirm-Vorschau",
            btnGrantPermissionsShizuku = "CAR OS-Berechtigungen gewähren (Shizuku)",

            msgExtractSuccess = "mTLS-Zertifikat extrahiert: %1\$s",
            msgDownloadSuccess = "mTLS-Zertifikat geladen: %1\$s",
            msgImportSuccess = "mTLS-Zertifikat importiert: %1\$s",
            msgOperationFailedFormat = "Fehlgeschlagen: %1\$s",
            msgModeSwitched = "Verbindungsmodus aktualisiert."
        )

        AppLanguage.FR -> AareIntegrationStrings(
            language = AppLanguage.FR,
            menuTitle = "Mode de connexion auto (Android Auto / CAR OS)",
            menuSubtitle = "Basculer entre Google Android Auto et le système CAR OS intégré via câble USB",
            screenTitle = "Connexion Véhicule & CAR OS",
            screenSubtitle = "Choisissez Google Android Auto ou remplacez-le entièrement par l'hôte open-source CAR OS intégré.",

            modeSectionTitle = "1. Mode de connexion au véhicule",
            modeGoogleAaTitle = "Google Android Auto (Hôte standard)",
            modeGoogleAaDesc = "Utilise Google Android Auto pour la liaison véhicule tout en exécutant Car Stage, AnyAuto et les applications patchées.",
            modeAareOsTitle = "CAR OS (Remplacer Android Auto)",
            modeAareOsDesc = "Remplacement complet via USB : Lanceur, modèles CarAppService, Media3, notifications et barre minimaliste masquée automatiquement.",
            modeAareDirectStageTitle = "CAR OS Direct Stage (100% Plein écran)",
            modeAareDirectStageDesc = "Relie directement le moteur USB/mTLS de CAR OS à Car Stage sur 100% de l'écran voiture avec multitouch natif.",

            statusCardTitle = "État de connexion et conflit USB",
            statusUsbInterceptLabel = "Récepteur USB filaire CAR OS",
            statusUsbActive = "Actif (Interception USB AOA)",
            statusUsbInactive = "Inactif (Priorité à Google AA)",
            statusGearheadLabel = "Paquet Google Android Auto",
            statusGearheadEnabled = "Activé",
            statusGearheadDisabled = "Gelé / Désactivé",
            statusGearheadMissing = "Non installé",
            statusProjectionLabel = "État de la session CAR OS",

            autoFreezeTitle = "Geler automatiquement Google Android Auto en mode CAR OS",
            autoFreezeDesc = "Désactive temporairement gearhead via Root / Shizuku / ADB local pour éviter les conflits USB, et le réactive au retour.",
            btnFreezeGearhead = "Geler Google AA",
            btnUnfreezeGearhead = "Activer Google AA",
            btnOpenGearheadInfo = "Infos de l'application",

            wiredPriorityBadge = "Priorité filaire USB (AOA)",
            wirelessToggleTitle = "Autoriser aussi CAR OS sans fil (Bluetooth + Wi-Fi)",
            wirelessToggleDesc = "Désactivé par défaut pour privilégier la stabilité par câble USB d'abord.",
            allPhoneAppsToggleTitle = "Afficher toutes les apps du téléphone sur CAR OS",
            allPhoneAppsToggleDesc = "Affiche et lance automatiquement toutes les applications du téléphone (même celles non compatibles Android Auto) via Shizuku, Root ou ADB sans fil local.",
            allowDrivingToggleTitle = "Autoriser les apps du téléphone en roulant",
            allowDrivingToggleDesc = "Désactive la restriction d'arrêt afin que les applications du téléphone et le clavier restent actifs en conduite.",
            splitScreenToggleTitle = "Écran partagé (2 applications en parallèle)",
            splitScreenToggleDesc = "Utilisez 2 applications côte à côte simultanément via le bouton d'écran partagé sur le Dock fixe ou par appui long sur une icône.",

            certSectionTitle = "2. Certificat mTLS de l'autoradio",
            certSectionHint = "Les écrans d'origine vérifient le certificat Google Automotive Link lors du handshake TLS 1.2. Extrayez-le d'Android Auto installé, téléchargez-le ou importez un APK/PEM.",
            certGoogleReady = "Certificat Google Automotive Link prêt",
            certSelfSignedOnly = "Auto-signé uniquement (Certificat Google requis d'origine)",
            certValidUntilFormat = "Valide jusqu'au %1\$s",
            certExpiredTag = "EXPIRÉ",
            btnExtractFromGearhead = "Extraire depuis AA installé",
            btnDownloadOnlineCert = "Télécharger le dernier certificat",
            btnImportCertOrApk = "Importer APK AA / PEM",
            btnRemoveCert = "Supprimer",

            actionsSectionTitle = "3. Paramètres avancés et aperçu CAR OS",
            btnOpenAareSettings = "Ouvrir les paramètres complets CAR OS",
            btnPreviewCarScreen = "Aperçu de l'écran voiture",
            btnGrantPermissionsShizuku = "Accorder les permissions CAR OS (Shizuku)",

            msgExtractSuccess = "Certificat mTLS extrait : %1\$s",
            msgDownloadSuccess = "Certificat mTLS téléchargé : %1\$s",
            msgImportSuccess = "Certificat mTLS importé : %1\$s",
            msgOperationFailedFormat = "Échec : %1\$s",
            msgModeSwitched = "Mode de connexion mis à jour."
        )
    }
}
