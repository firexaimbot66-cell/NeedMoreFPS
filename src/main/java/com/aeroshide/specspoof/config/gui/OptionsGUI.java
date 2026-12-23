package com.aeroshide.specspoof.config.gui;

import com.aeroshide.rose_bush.gui.IntFieldWidget;
import com.aeroshide.specspoof.SpecSpoofClient;
import com.aeroshide.specspoof.config.DataHolder;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.util.function.IntSupplier;

public class OptionsGUI extends Screen {

    private final Screen parent;
    private int pageContext = 0;

    // Page 0: hardware strings + disable threshold
    private EditBox cpuNameField;
    private Button resetCPUnameField;
    private EditBox gpuNameField;
    private Button resetGPUnameField;
    private AbstractSliderButton thresholdSlider;

    // Page 1: the 5 realistic-FPS condition values
    private final IntFieldWidget[] fpsFields = new IntFieldWidget[5];
    private final Button[] fpsResetButtons = new Button[5];
    private static final String[] FPS_KEYS = {
            "needmorefps.fpsPeak", "needmorefps.fpsNoNpc", "needmorefps.fpsLowCrowd",
            "needmorefps.fpsHighCrowd", "needmorefps.fpsHeavy"};
    private static final int[] FPS_DEFAULTS = {1000, 850, 650, 420, 300};

    // Page 2: GPU vendor/driver/backend
    private EditBox gpuDriverField;
    private Button resetgpuDriverField;
    private EditBox gpuVendorField;
    private Button resetgpuVendorField;
    private EditBox gpuBackendField;
    private Button resetgpuBackendField;

    private Button nextPageButton;
    private Button prevPageButton;

    private Number tempDFPST = DataHolder.getDisableFPSThreshold();

    public OptionsGUI(Screen parent) {
        super(Component.translatable("needmorefps.configScreen"));
        this.parent = parent;
    }

    @Override
    public void init() {
        // --- Page 0
        this.cpuNameField = new EditBox(this.font, this.width / 2 - 100, 44, 200, 20, Component.translatable("needmorefps.cpu"));
        this.cpuNameField.setMaxLength(64);
        this.cpuNameField.setValue(DataHolder.getDaCPUName());
        this.resetCPUnameField = this.addRenderableWidget(Button.builder(Component.literal("R"), (button) -> {
            cpuNameField.setValue(DataHolder.fetchCPUData());
        }).bounds(this.cpuNameField.getX() + 205, this.cpuNameField.getY(), 20, 20).build());

        this.gpuNameField = new EditBox(this.font, this.width / 2 - 100, 44 + 35, 200, 20, Component.translatable("needmorefps.gpu"));
        this.gpuNameField.setMaxLength(64);
        this.gpuNameField.setValue(DataHolder.getDaGPUName());
        this.resetGPUnameField = this.addRenderableWidget(Button.builder(Component.literal("R"), (button) -> {
            gpuNameField.setValue(DataHolder.getRealGPUName());
        }).bounds(this.gpuNameField.getX() + 205, this.gpuNameField.getY(), 20, 20).build());

        this.thresholdSlider = new AbstractSliderButton(this.width / 2 - 100, 44 + 70, 200, 20,
                Component.translatable("needmorefps.fpsThres", getTextForSlider(DataHolder.getDisableFPSThreshold())),
                (DataHolder.getDisableFPSThreshold() - 1.0) / (260.0 - 1.0)) {
            protected void updateMessage() {
                setMessage(Component.translatable("needmorefps.fpsThres", getTextForSlider((value * (260.0 - 1.0) + 1.0))));
            }
            protected void applyValue() {
                tempDFPST = ((value * (260.0 - 1.0) + 1.0) >= 260) ? 999999 : (value * (260.0 - 1.0) + 1.0);
            }
        };

        // --- Page 1: 5 condition FPS fields
        IntSupplier[] getters = {DataHolder::getPeakFPS, DataHolder::getNoNpcFPS,
                DataHolder::getLowCrowdFPS, DataHolder::getHighCrowdFPS, DataHolder::getHeavyLoadFPS};
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            this.fpsFields[i] = new IntFieldWidget(this.font, this.width / 2 - 100, 44 + i * 35, 200, 20,
                    Component.translatable(FPS_KEYS[i]));
            this.fpsFields[i].setMaxLength(6);
            this.fpsFields[i].setValue(String.valueOf(getters[i].getAsInt()));
            this.fpsResetButtons[i] = this.addRenderableWidget(Button.builder(Component.literal("R"), (button) -> {
                fpsFields[idx].setValue(String.valueOf(FPS_DEFAULTS[idx]));
            }).bounds(this.fpsFields[i].getX() + 205, this.fpsFields[i].getY(), 20, 20).build());
        }

        // --- Page 2
        this.gpuVendorField = new EditBox(this.font, this.width / 2 - 100, 44, 200, 20, Component.translatable("needmorefps.gpuVendor"));
        this.gpuVendorField.setMaxLength(64);
        this.gpuVendorField.setValue(DataHolder.getDaGPUVendor());
        this.resetgpuVendorField = this.addRenderableWidget(Button.builder(Component.literal("R"), (button) -> {
            gpuVendorField.setValue(DataHolder.getRealGPUVendor());
        }).bounds(this.gpuVendorField.getX() + 205, this.gpuVendorField.getY(), 20, 20).build());

        this.gpuDriverField = new EditBox(this.font, this.width / 2 - 100, 44 + 35, 200, 20, Component.translatable("needmorefps.gpuDriver"));
        this.gpuDriverField.setMaxLength(64);
        this.gpuDriverField.setValue(DataHolder.getDaGPUDriver());
        this.resetgpuDriverField = this.addRenderableWidget(Button.builder(Component.literal("R"), (button) -> {
            gpuDriverField.setValue(DataHolder.getRealGPUDriver());
        }).bounds(this.gpuDriverField.getX() + 205, this.gpuDriverField.getY(), 20, 20).build());

        this.gpuBackendField = new EditBox(this.font, this.width / 2 - 100, 44 + 70, 200, 20, Component.translatable("needmorefps.gpuBackend"));
        this.gpuBackendField.setMaxLength(64);
        this.gpuBackendField.setValue(DataHolder.getDaGPUBackend());
        this.resetgpuBackendField = this.addRenderableWidget(Button.builder(Component.literal("R"), (button) -> {
            gpuBackendField.setValue(DataHolder.getRealGPUBackend());
        }).bounds(this.gpuBackendField.getX() + 205, this.gpuBackendField.getY(), 20, 20).build());

        // --- Shared buttons
        this.addRenderableWidget(Button.builder(Component.translatable("needmorefps.discard"), (button) -> {
            minecraft.gui.setScreen(this.parent);
        }).bounds(this.width / 2 - 110, this.height / 2 + 90, 100, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("needmorefps.save"), (button) -> {
            try {
                writeConfig();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            DataHolder.fetchOptions();
            minecraft.gui.setScreen(this.parent);
        }).bounds(this.width / 2 + 20, this.height / 2 + 90, 100, 20).build());

        this.nextPageButton = this.addRenderableWidget(Button.builder(Component.literal(">"), (button) -> {
            changePage(1);
        }).bounds(this.width / 2 + 70, this.height / 2 + 60, 30, 20).build());

        this.prevPageButton = this.addRenderableWidget(Button.builder(Component.literal("<"), (button) -> {
            changePage(-1);
        }).bounds(this.width / 2 - 100, this.height / 2 + 60, 30, 20).build());

        this.setInitialFocus(this.cpuNameField);
        this.addRenderableWidget(this.cpuNameField);
        this.addRenderableWidget(this.gpuNameField);
        this.addRenderableWidget(this.thresholdSlider);
        for (IntFieldWidget f : this.fpsFields) this.addRenderableWidget(f);
        this.addRenderableWidget(this.gpuVendorField);
        this.addRenderableWidget(this.gpuDriverField);
        this.addRenderableWidget(this.gpuBackendField);

        renderPage();
    }

    @Override
    public void extractRenderState(final @NonNull GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, this.title, this.width / 2, 20, 0xFFFFFFFF);

        if (pageContext == 0) {
            label(graphics, "needmorefps.cpu", this.cpuNameField.getY());
            label(graphics, "needmorefps.gpu", this.gpuNameField.getY());
        } else if (pageContext == 1) {
            for (int i = 0; i < 5; i++) label(graphics, FPS_KEYS[i], this.fpsFields[i].getY());
        } else if (pageContext == 2) {
            label(graphics, "needmorefps.gpuVendor", this.gpuVendorField.getY());
            label(graphics, "needmorefps.gpuDriver", this.gpuDriverField.getY());
            label(graphics, "needmorefps.gpuBackend", this.gpuBackendField.getY());
        }
    }

    private void label(GuiGraphicsExtractor graphics, String key, int fieldY) {
        graphics.text(this.font, Component.translatable(key), this.width / 2 - 100, fieldY - 10, 0xFFA0A0A0);
    }

    private void writeConfig() throws IOException {
        SpecSpoofClient.config.setOption("CPU", this.cpuNameField.getValue());
        SpecSpoofClient.config.setOption("GPU", this.gpuNameField.getValue());
        SpecSpoofClient.config.setOption("PeakFPS", parseOr(this.fpsFields[0], FPS_DEFAULTS[0]));
        SpecSpoofClient.config.setOption("NoNpcFPS", parseOr(this.fpsFields[1], FPS_DEFAULTS[1]));
        SpecSpoofClient.config.setOption("LowCrowdFPS", parseOr(this.fpsFields[2], FPS_DEFAULTS[2]));
        SpecSpoofClient.config.setOption("HighCrowdFPS", parseOr(this.fpsFields[3], FPS_DEFAULTS[3]));
        SpecSpoofClient.config.setOption("HeavyLoadFPS", parseOr(this.fpsFields[4], FPS_DEFAULTS[4]));
        SpecSpoofClient.config.setOption("DisableFakeFPSThreshold", tempDFPST);
        SpecSpoofClient.config.setOption("GPUDriverVersion", this.gpuDriverField.getValue());
        SpecSpoofClient.config.setOption("GPUVendor", this.gpuVendorField.getValue());
        SpecSpoofClient.config.setOption("GPUBackend", this.gpuBackendField.getValue());
    }

    private int parseOr(IntFieldWidget field, int fallback) {
        try {
            return Math.max(1, Integer.parseInt(field.getValue().trim()));
        } catch (Exception e) {
            return fallback;
        }
    }

    private void changePage(int a) {
        pageContext = Math.max(0, Math.min(2, pageContext + a));
        renderPage();
    }

    private void renderPage() {
        boolean p0 = pageContext == 0, p1 = pageContext == 1, p2 = pageContext == 2;
        this.cpuNameField.visible = p0;
        this.resetCPUnameField.visible = p0;
        this.gpuNameField.visible = p0;
        this.resetGPUnameField.visible = p0;
        this.thresholdSlider.visible = p0;
        for (int i = 0; i < 5; i++) {
            this.fpsFields[i].visible = p1;
            this.fpsResetButtons[i].visible = p1;
        }
        this.gpuVendorField.visible = p2;
        this.resetgpuVendorField.visible = p2;
        this.gpuDriverField.visible = p2;
        this.resetgpuDriverField.visible = p2;
        this.gpuBackendField.visible = p2;
        this.resetgpuBackendField.visible = p2;
        this.prevPageButton.active = pageContext > 0;
        this.nextPageButton.active = pageContext < 2;
    }

    private Component getTextForSlider(double a) {
        if (a <= 1) {
            return Component.translatable("needmorefps.fraud");
        } else if (a >= 260) {
            return Component.translatable("needmorefps.honest");
        }
        return Component.literal((int) a + " FPS");
    }
}
