package app.toque.ui.screens

import android.text.InputType
import android.util.TypedValue
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import app.toque.core.i18n.tr
import app.toque.core.mqtt.RobotStatus
import app.toque.ui.Icon
import app.toque.ui.MainActivity
import app.toque.ui.Screen
import app.toque.ui.Ui

/** Réglages › Téléphone › Home Assistant : l'état du robot publié en MQTT, en lecture seule ([app.toque.HomeAssistant]). */
class HomeAssistantScreen(a: MainActivity) : Screen(a) {
    override val title = "Home Assistant (MQTT)"
    private lateinit var scroll: ScrollView
    private lateinit var intro: TextView
    private lateinit var form: LinearLayout
    private lateinit var saveRow: LinearLayout
    private lateinit var host: EditText
    private lateinit var port: EditText
    private lateinit var user: EditText
    private lateinit var pass: EditText
    private lateinit var topic: EditText
    private lateinit var status: TextView

    override fun build(): View {
        val p = a.prefs
        val col = Ui.vertical(c)
        col.setPadding(Ui.u(24), Ui.u(6), Ui.u(24), Ui.u(20))
        val card = Ui.card(c, 24f)
        card.setPadding(Ui.u(24), Ui.u(16), Ui.u(24), Ui.u(20))
        col.addView(card, Ui.lp())
        card.addView(Ui.switchRow(c, tr("Publier l'état vers Home Assistant (MQTT)"), p.mqttEnabled) { on ->
            p.mqttEnabled = on
            form.visibility = if (on) View.VISIBLE else View.GONE
            a.app.homeAssistant.restart()
        })
        intro = Ui.text(c, tr("Envoie l'état du robot (température, balance, cuisson, recette en cours) en lecture seule vers votre serveur MQTT. Rien ne peut commander le robot depuis MQTT. Le mot de passe n'est pas chiffré : gardez ce serveur sur votre réseau."),
            16f, Ui.TEXT2).apply { setLineSpacing(0f, 1.15f) }
        card.addView(intro, Ui.lp(t = 8))
        form = Ui.vertical(c)
        form.visibility = if (p.mqttEnabled) View.VISIBLE else View.GONE
        host = field(p.mqttHost, tr("Adresse du serveur MQTT"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
        port = field(p.mqttPort.toString(), "Port", InputType.TYPE_CLASS_NUMBER)
        form.addView(pair(host, port, Ui.u(120)), Ui.lp(t = 16))
        user = field(p.mqttUser, tr("Utilisateur (optionnel)"), InputType.TYPE_CLASS_TEXT)
        pass = field(p.mqttPassword, tr("Mot de passe (optionnel)"), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        form.addView(pair(user, pass), Ui.lp(t = 10))
        topic = field(p.mqttTopic, tr("Préfixe MQTT (ex. toque)"), InputType.TYPE_CLASS_TEXT, EditorInfo.IME_ACTION_DONE)
        topic.setOnEditorActionListener { _, _, _ -> save(); true }
        saveRow = pair(topic, Ui.button(c, tr("Enregistrer"), Ui.Style.PRIMARY, Icon.Kind.CHECK, height = 54, textSize = 18f) { save() }, Ui.WRAP)
        form.addView(saveRow, Ui.lp(t = 10))
        status = Ui.text(c, "", 16f, Ui.TEXT2).apply { setLineSpacing(0f, 1.15f) }
        form.addView(status, Ui.lp(t = 10))
        card.addView(form, Ui.lp())
        scroll = Ui.scroll(c, col).apply { isVerticalScrollBarEnabled = true }
        return scroll
    }

    /** Deux champs côte à côte ; [second] : la largeur du deuxième (0 : autant que le premier). */
    private fun pair(left: View, right: View, second: Int = 0): LinearLayout = Ui.horizontal(c).apply {
        addView(left, LinearLayout.LayoutParams(0, Ui.u(54), 1f).apply { rightMargin = Ui.u(10) })
        addView(right, LinearLayout.LayoutParams(second, Ui.u(54), if (second == 0) 1f else 0f))
    }

    private fun field(value: String, hint: String, type: Int, action: Int = EditorInfo.IME_ACTION_NEXT) = EditText(c).apply {
        setText(value)
        this.hint = hint
        setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.uf(19f))
        setTextColor(Ui.TEXT)
        setHintTextColor(Ui.TEXT3)
        setSingleLine()
        inputType = type
        imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or action
        typeface = Ui.REGULAR
        background = Ui.round(Ui.SURFACE2, 16f, Ui.STROKE, 1f)
        setPadding(Ui.u(14), 0, Ui.u(14), 0)
        setOnFocusChangeListener { _, has -> if (has && a.keyboardHeight > 0) reveal() }
    }

    private fun reveal() = Ui.revealInScroll(scroll, host, saveRow, 10)

    private fun save() {
        a.hideKeyboard()
        val p = a.prefs
        p.mqttHost = host.text.toString().trim()
        p.mqttPort = (port.text.toString().trim().toIntOrNull() ?: 1883).coerceIn(1, 65535)
        p.mqttUser = user.text.toString().trim()
        p.mqttPassword = pass.text.toString()
        p.mqttTopic = RobotStatus.sanitizeBaseTopic(topic.text.toString())
        port.setText(p.mqttPort.toString())
        topic.setText(p.mqttTopic)
        a.app.homeAssistant.restart()
        a.toast(tr("Réglages MQTT enregistrés"), Ui.OK)
    }

    override fun onKeyboard(visible: Boolean) {
        intro.visibility = if (visible) View.GONE else View.VISIBLE
        if (visible) reveal()
    }

    override fun onShow() {
        Ui.setText(status, a.app.homeAssistant.status)
        a.app.homeAssistant.listener = { s -> Ui.setText(status, s) }
    }

    override fun onHide() {
        a.app.homeAssistant.listener = null
    }
}
