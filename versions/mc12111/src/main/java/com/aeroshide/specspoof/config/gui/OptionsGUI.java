package com.aeroshide.specspoof.config.gui;

import com.aeroshide.specspoof.SpecSpoofClient;
import com.aeroshide.specspoof.config.DataHolder;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.io.IOException;
import java.util.function.IntSupplier;

public class OptionsGUI extends Screen {
    private final Screen parent;
    private int pageContext = 0;

    private TextFieldWidget cpuNameField;
    private ButtonWidget resetCPUnameField;
    private TextFieldWidget gpuNameField;
    private ButtonWidget resetGPUnameField;
    private SliderWidget thresholdSlider;

    private final TextFieldWidget[] fpsFields = new TextFieldWidget[5];
    private final ButtonWidget[] fpsResetButtons = new ButtonWidget[5];
    private static final String[] FPS_KEYS = {
            "needmorefps.fpsPeak", "needmorefps.fpsNoNpc", "needmorefps.fpsLowCrowd",
            "needmorefps.fpsHighCrowd", "needmorefps.fpsHeavy"};
    private static final int[] FPS_DEFAULTS = {1000, 850, 650, 420, 300};

    private TextFieldWidget gpuDriverField;
    private ButtonWidget resetgpuDriverField;
    private TextFieldWidget gpuVendorField;
    private ButtonWidget resetgpuVendorField;
    private TextFieldWidget gpuBackendField;
    private ButtonWidget resetgpuBackendField;

    private ButtonWidget nextPageButton;
    private ButtonWidget prevPageButton;
    private Number tempDFPST = DataHolder.getDisableFPSThreshold();

    public OptionsGUI(Screen parent) {
        super(Text.translatable("needmorefps.configScreen"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.cpuNameField = new TextFieldWidget(this.textRenderer, this.width / 2 - 100, 44, 200, 20, Text.translatable("needmorefps.cpu"));
        this.cpuNameField.setMaxLength(64);
        this.cpuNameField.setText(DataHolder.getDaCPUName());
        this.resetCPUnameField = this.addDrawableChild(ButtonWidget.builder(Text.literal("R"), b ->
                cpuNameField.setText(DataHolder.fetchCPUData()))
                .dimensions(this.cpuNameField.getX() + 205, this.cpuNameField.getY(), 20, 20).build());

        this.gpuNameField = new TextFieldWidget(this.textRenderer, this.width / 2 - 100, 79, 200, 20, Text.translatable("needmorefps.gpu"));
        this.gpuNameField.setMaxLength(64);
        this.gpuNameField.setText(DataHolder.getDaGPUName());
        this.resetGPUnameField = this.addDrawableChild(ButtonWidget.builder(Text.literal("R"), b ->
                gpuNameField.setText(DataHolder.getRealGPUName()))
                .dimensions(this.gpuNameField.getX() + 205, this.gpuNameField.getY(), 20, 20).build());

        this.thresholdSlider = new SliderWidget(this.width / 2 - 115, 114, 230, 20,
                Text.translatable("needmorefps.fpsThres", getTextForSlider(DataHolder.getDisableFPSThreshold())),
                (DataHolder.getDisableFPSThreshold() - 1.0) / 259.0) {
            @Override protected void updateMessage() {
                setMessage(Text.translatable("needmorefps.fpsThres", getTextForSlider(value * 259.0 + 1.0)));
            }
            @Override protected void applyValue() {
                tempDFPST = (value * 259.0 + 1.0 >= 260) ? 999999 : (value * 259.0 + 1.0);
            }
        };

        IntSupplier[] getters = {DataHolder::getPeakFPS, DataHolder::getNoNpcFPS,
                DataHolder::getLowCrowdFPS, DataHolder::getHighCrowdFPS, DataHolder::getHeavyLoadFPS};
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            this.fpsFields[i] = new TextFieldWidget(this.textRenderer, this.width / 2 - 100, 44 + i * 35, 200, 20,
                    Text.translatable(FPS_KEYS[i]));
            this.fpsFields[i].setMaxLength(6);
            this.fpsFields[i].setText(String.valueOf(getters[i].getAsInt()));
            this.fpsResetButtons[i] = this.addDrawableChild(ButtonWidget.builder(Text.literal("R"), b ->
                    fpsFields[idx].setText(String.valueOf(FPS_DEFAULTS[idx])))
                    .dimensions(this.fpsFields[i].getX() + 205, this.fpsFields[i].getY(), 20, 20).build());
        }

        this.gpuVendorField = field(44, "needmorefps.gpuVendor", DataHolder.getDaGPUVendor());
        this.resetgpuVendorField = reset(this.gpuVendorField, DataHolder::getRealGPUVendor);
        this.gpuDriverField = field(79, "needmorefps.gpuDriver", DataHolder.getDaGPUDriver());
        this.resetgpuDriverField = reset(this.gpuDriverField, DataHolder::getRealGPUDriver);
        this.gpuBackendField = field(114, "needmorefps.gpuBackend", DataHolder.getDaGPUBackend());
        this.resetgpuBackendField = reset(this.gpuBackendField, DataHolder::getRealGPUBackend);

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("needmorefps.discard"), b ->
                this.client.setScreen(this.parent)).dimensions(this.width / 2 - 110, this.height / 2 + 90, 100, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.translatable("needmorefps.save"), b -> {
            try { writeConfig(); } catch (IOException e) { throw new RuntimeException(e); }
            DataHolder.fetchOptions();
            this.client.setScreen(this.parent);
        }).dimensions(this.width / 2 + 20, this.height / 2 + 90, 100, 20).build());

        this.nextPageButton = this.addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> changePage(1))
                .dimensions(this.width / 2 + 70, this.height / 2 + 60, 30, 20).build());
        this.prevPageButton = this.addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> changePage(-1))
                .dimensions(this.width / 2 - 100, this.height / 2 + 60, 30, 20).build());

        this.setInitialFocus(this.cpuNameField);
        this.addDrawableChild(this.cpuNameField);
        this.addDrawableChild(this.gpuNameField);
        this.addDrawableChild(this.thresholdSlider);
        for (TextFieldWidget f : this.fpsFields) this.addDrawableChild(f);
        this.addDrawableChild(this.gpuVendorField);
        this.addDrawableChild(this.gpuDriverField);
        this.addDrawableChild(this.gpuBackendField);
        renderPage();
    }

    private TextFieldWidget field(int y, String key, String value) {
        TextFieldWidget f = new TextFieldWidget(this.textRenderer, this.width / 2 - 100, y, 200, 20, Text.translatable(key));
        f.setMaxLength(64);
        f.setText(value);
        return f;
    }

    private ButtonWidget reset(TextFieldWidget target, java.util.function.Supplier<String> real) {
        return this.addDrawableChild(ButtonWidget.builder(Text.literal("R"), b -> target.setText(real.get()))
                .dimensions(target.getX() + 205, target.getY(), 20, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 0xFFFFFFFF);
        if (pageContext == 0) {
            label(context, "needmorefps.cpu", this.cpuNameField.getY());
            label(context, "needmorefps.gpu", this.gpuNameField.getY());
        } else if (pageContext == 1) {
            for (int i = 0; i < 5; i++) label(context, FPS_KEYS[i], this.fpsFields[i].getY());
        } else {
            label(context, "needmorefps.gpuVendor", this.gpuVendorField.getY());
            label(context, "needmorefps.gpuDriver", this.gpuDriverField.getY());
            label(context, "needmorefps.gpuBackend", this.gpuBackendField.getY());
        }
    }

    private void label(DrawContext context, String key, int fieldY) {
        context.drawTextWithShadow(this.textRenderer, Text.translatable(key), this.width / 2 - 100, fieldY - 10, 0xFFA0A0A0);
    }

    private void writeConfig() throws IOException {
        SpecSpoofClient.config.setOption("CPU", this.cpuNameField.getText());
        SpecSpoofClient.config.setOption("GPU", this.gpuNameField.getText());
        SpecSpoofClient.config.setOption("PeakFPS", parseOr(this.fpsFields[0], FPS_DEFAULTS[0]));
        SpecSpoofClient.config.setOption("NoNpcFPS", parseOr(this.fpsFields[1], FPS_DEFAULTS[1]));
        SpecSpoofClient.config.setOption("LowCrowdFPS", parseOr(this.fpsFields[2], FPS_DEFAULTS[2]));
        SpecSpoofClient.config.setOption("HighCrowdFPS", parseOr(this.fpsFields[3], FPS_DEFAULTS[3]));
        SpecSpoofClient.config.setOption("HeavyLoadFPS", parseOr(this.fpsFields[4], FPS_DEFAULTS[4]));
        SpecSpoofClient.config.setOption("DisableFakeFPSThreshold", tempDFPST);
        SpecSpoofClient.config.setOption("GPUDriverVersion", this.gpuDriverField.getText());
        SpecSpoofClient.config.setOption("GPUVendor", this.gpuVendorField.getText());
        SpecSpoofClient.config.setOption("GPUBackend", this.gpuBackendField.getText());
    }

    private int parseOr(TextFieldWidget field, int fallback) {
        try { return Math.max(1, Integer.parseInt(field.getText().trim())); }
        catch (Exception e) { return fallback; }
    }

    private void changePage(int a) {
        pageContext = Math.max(0, Math.min(2, pageContext + a));
        renderPage();
    }

    private void renderPage() {
        boolean p0 = pageContext == 0, p1 = pageContext == 1, p2 = pageContext == 2;
        this.cpuNameField.visible = p0; this.resetCPUnameField.visible = p0;
        this.gpuNameField.visible = p0; this.resetGPUnameField.visible = p0;
        this.thresholdSlider.visible = p0;
        for (int i = 0; i < 5; i++) { this.fpsFields[i].visible = p1; this.fpsResetButtons[i].visible = p1; }
        this.gpuVendorField.visible = p2; this.resetgpuVendorField.visible = p2;
        this.gpuDriverField.visible = p2; this.resetgpuDriverField.visible = p2;
        this.gpuBackendField.visible = p2; this.resetgpuBackendField.visible = p2;
        this.prevPageButton.active = pageContext > 0;
        this.nextPageButton.active = pageContext < 2;
    }

    private Text getTextForSlider(double a) {
        if (a <= 1) return Text.translatable("needmorefps.fraud");
        if (a >= 260) return Text.translatable("needmorefps.honest");
        return Text.literal((int) a + " FPS");
    }
}
