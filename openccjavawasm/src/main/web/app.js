import {createDictionaryUI} from "./dictionaries.js";
import ccAdapter from "./openccJavaAdapter.js";
import {Annotation, EditorState, StateField} from "https://esm.sh/@codemirror/state";
import {EditorView, keymap, lineNumbers} from "https://esm.sh/@codemirror/view";
import {defaultKeymap, history, historyKeymap, isolateHistory} from "https://esm.sh/@codemirror/commands";
import {detectCjkEncoding} from "./cjkEncodingDetector.js";

const configInput = document.getElementById("config");
const configDescription = document.getElementById("configDescription");
const officeDrop = document.getElementById("officeDrop");
const officeFile = document.getElementById("officeFile");
const officeResult = document.getElementById("officeResult");
const officeResultText = document.getElementById("officeResultText");
const officeDownloadBtn = document.getElementById("officeDownloadBtn");
const openedFileName = document.getElementById("openedFileName");
const downloadOutputBtn = document.getElementById("downloadOutputBtn");
const outputDownloadLink = document.getElementById("outputDownloadLink");
const out = document.getElementById("out");

const configDescriptions = {
    s2t: "Simplified Chinese → Traditional Chinese",
    t2s: "Traditional Chinese → Simplified Chinese",

    s2tw: "Simplified Chinese → Traditional Chinese (Taiwan)",
    s2twp: "Simplified Chinese → Traditional Chinese (Taiwan, phrases)",
    tw2s: "Traditional Chinese (Taiwan) → Simplified Chinese",
    tw2sp: "Traditional Chinese (Taiwan, phrases) → Simplified Chinese",

    s2hk: "Simplified Chinese → Traditional Chinese (Hong Kong)",
    s2hkp: "Simplified Chinese → Traditional Chinese (Hong Kong, phrases)",
    hk2s: "Traditional Chinese (Hong Kong) → Simplified Chinese",
    hk2sp: "Traditional Chinese (Hong Kong, phrases) → Simplified Chinese",

    t2tw: "Traditional Chinese → Traditional Chinese (Taiwan)",
    t2twp: "Traditional Chinese → Traditional Chinese (Taiwan, phrases)",
    tw2t: "Traditional Chinese (Taiwan) → Traditional Chinese",
    tw2tp: "Traditional Chinese (Taiwan, phrases) → Traditional Chinese",

    t2hk: "Traditional Chinese → Traditional Chinese (Hong Kong)",
    t2hkp: "Traditional Chinese → Traditional Chinese (Hong Kong, phrases)",
    hk2t: "Traditional Chinese (Hong Kong) → Traditional Chinese",
    hk2tp: "Traditional Chinese (Hong Kong, phrases) → Traditional Chinese",

    t2jp: "Traditional Chinese → Japanese Shinjitai",
    jp2t: "Japanese Shinjitai → Traditional Chinese",
    s2seal: "Simplified Chinese → Small Seal Script",
    t2seal: "Traditional Chinese → Small Seal Script",
    seal2s: "Small Seal Script → Simplified Chinese",
    seal2t: "Small Seal Script → Traditional Chinese"
};

function updateConfigDescription() {
    configDescription.textContent =
        configDescriptions[configInput.value] ?? "";
}

let cc = null;
let officeDownloadUrl = null;
let officeDownloadName = "";
let officeBusy = false;
let dictionaryUI = null;
let outputDownloadUrl = null;

let openedTextFileName = "";
let openedTextFileBytes = null;

function clearOpenedTextFile() {
    openedTextFileName = "";
    openedTextFileBytes = null;
    openedFileName.textContent = "";
}

function countCodePoints(doc, from = 0, to = doc.length) {
    let count = to - from;
    if (!count) return 0;

    // Text's iterator yields chunks within lines and standalone line breaks.
    const cursor = doc.iterRange(from, to);
    while (!cursor.next().done) {
        const {value, lineBreak} = cursor;
        if (lineBreak) continue;
        for (let i = 0; i < value.length - 1; i++) {
            if (value.codePointAt(i) > 0xffff) {
                count--;
                i++;
            }
        }
    }
    return count;
}

function pairCrosses(doc, pos) {
    return pos > 0 && pos < doc.length && doc.sliceString(pos - 1, pos + 1).codePointAt(0) > 0xffff ? 1 : 0;
}

function countChangedRange(doc, from, to) {
    // Include pairs crossing an edge, even for an empty insertion/deletion range.
    return countCodePoints(doc, from, to) - pairCrosses(doc, from) -
        (from === to ? 0 : pairCrosses(doc, to));
}

const replacementCount = Annotation.define();
const codePointCount = StateField.define({
    create: state => countCodePoints(state.doc),
    update(count, transaction) {
        if (!transaction.docChanged) return count;
        const preparedCount = transaction.annotation(replacementCount);
        if (preparedCount !== undefined) return preparedCount;

        const previous = transaction.startState.doc;
        const current = transaction.newDoc;
        let updated = count;
        transaction.changes.iterChangedRanges((fromA, toA, fromB, toB) => {
            const removed = fromA === 0 && toA === previous.length
                ? count : countChangedRange(previous, fromA, toA);
            updated += countChangedRange(current, fromB, toB) - removed;
        });
        return updated;
    }
});

const inputCount = document.getElementById("inputCount");
const outputCount = document.getElementById("outputCount");
const inputExtensions = editorExtensions(inputCount, false, clearOpenedTextFile);
const editorLeft = createEditor(
    document.getElementById("editor-left"), "汉字转换测试", inputExtensions, inputCount
);

const editorRight = createEditor(
    document.getElementById("editor-right"), "", editorExtensions(outputCount, true), outputCount
);

document.getElementById("deTofuBtn").disabled = true;
document.getElementById("normalizeBtn").disabled = true;
document.getElementById("gbMojibakeBtn").disabled = true;
document.getElementById("btn").disabled = true;

try {
    out.textContent = "Loading engine...";

    await ccAdapter.initialize();

    cc = ccAdapter;
    dictionaryUI = createDictionaryUI(cc, configInput, message => {
        out.textContent = message;
    }, () => officeBusy);

    const configs = cc.getSupportedConfigs();

    for (const config of configs) {
        const option = document.createElement("option");
        option.value = config.toString();
        option.textContent = config.toString();

        if (config === "s2t") {
            option.selected = true;
        }

        configInput.appendChild(option);
    }

    updateConfigDescription();
    document.getElementById("supported").textContent = configs.join(", ");

    document.getElementById("normalizeBtn").disabled = false;
    document.getElementById("gbMojibakeBtn").disabled = false;
    document.getElementById("btn").disabled = false;
    officeDrop.classList.remove("disabled");
    officeDrop.setAttribute("aria-disabled", "false");

    document.getElementById("deTofuBtn").disabled = false;

    const runtime = cc.getBackend() === "wasm"
        ? "WebAssembly GC"
        : "JavaScript";
    document.getElementById("backendStatus").textContent =
        `Java Runtime: TeaVM ${cc.getTeaVMVersion()} · ${runtime}. ${cc.getBackendNotice()}`;
    out.textContent =
        `OpenccJava v${cc.getVersion()} loaded. (${configs.length} configs available)`;
    document.documentElement.dataset.ready = 'true';
} catch (err) {
    out.textContent = `Failed to load OpenccJava: ${err}`;
    document.documentElement.dataset.ready = 'failed';
    console.error(err);
}

function editorExtensions(counter, readOnly, onDocChanged) {
    const extensions = [
        lineNumbers(),
        codePointCount,
        EditorView.updateListener.of(update => {
            if (update.docChanged) {
                renderCount(counter, update.state);
                onDocChanged?.();
            }
        }),
        EditorView.lineWrapping,
        EditorView.editable.of(!readOnly),
        EditorState.readOnly.of(readOnly),
        keymap.of(readOnly ? defaultKeymap : [...defaultKeymap, ...historyKeymap])
    ];

    if (!readOnly) {
        extensions.push(history());
    }
    return extensions;
}

function renderCount(counter, state) {
    counter.textContent = state.field(codePointCount).toLocaleString();
}

function createEditor(parent, text, extensions, counter) {
    const state = EditorState.create({doc: text, extensions});
    renderCount(counter, state);
    return new EditorView({parent, state});
}

function getEditorText(editor) {
    return editor.state.doc.toString();
}

function setEditorText(editor, text, annotations) {
    editor.dispatch({
        changes: {
            from: 0,
            to: editor.state.doc.length,
            insert: text
        },
        annotations
    });
}

function setInputEditorText(text) {
    setEditorText(editorLeft, text, isolateHistory.of("full"));
}

function startInputSession(text) {
    const state = EditorState.create({doc: text, extensions: inputExtensions});
    editorLeft.setState(state);
    renderCount(inputCount, state);
    return state;
}

const textFile = document.getElementById("textFile");
const textEncoding = document.getElementById("textEncoding");

function decodeTextBytes(bytes, encoding, fatal = false) {
    if (encoding !== "utf-32le" && encoding !== "utf-32be") {
        return new TextDecoder(encoding, {fatal}).decode(bytes);
    }

    const littleEndian = encoding === "utf-32le";
    const data = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
    let offset = data.byteLength >= 4 && data.getUint32(0, littleEndian) === 0xfeff ? 4 : 0;
    let text = "";
    for (; offset + 4 <= data.byteLength; offset += 4) {
        const codePoint = data.getUint32(offset, littleEndian);
        if (codePoint > 0x10ffff || (codePoint >= 0xd800 && codePoint <= 0xdfff)) {
            if (fatal) throw new Error("Invalid UTF-32 code point");
            text += "\ufffd";
        } else {
            text += String.fromCodePoint(codePoint);
        }
    }
    if (offset !== data.byteLength) {
        if (fatal) throw new Error("Incomplete UTF-32 code point");
        text += "\ufffd";
    }
    return text;
}

function refreshOpenedTextFile() {
    if (!openedTextFileBytes) {
        return;
    }

    try {
        const text = decodeTextBytes(openedTextFileBytes, textEncoding.value);
        const state = startInputSession(text);
        // Default CodeMirror line splitting collapses CRLF to one LF.
        const rawCount = state.field(codePointCount) + text.length - state.doc.length;

        out.textContent =
            `Opened ${openedTextFileName} as ${textEncoding.options[textEncoding.selectedIndex].text} ` +
            `(${rawCount.toLocaleString()} characters).`;
    } catch (err) {
        out.textContent =
            `Failed to decode file as ${textEncoding.value}: ${err instanceof Error ? err.message : err}`;
        console.error(err);
    }
}

document.getElementById("openFileBtn").onclick = () => {
    textFile.click();
};

textFile.addEventListener("change", async () => {
    const file = textFile.files?.[0];
    if (!file) {
        return;
    }

    try {
        openedTextFileBytes = new Uint8Array(await file.arrayBuffer());
        openedTextFileName = file.name;

        const detected = detectCjkEncoding(openedTextFileBytes);
        if (detected.detected) {
            textEncoding.value = detected.encoding;
        }

        openedFileName.textContent = file.name;
        refreshOpenedTextFile();
    } catch (err) {
        clearOpenedTextFile();
        out.textContent =
            `Failed to open file: ${err instanceof Error ? err.message : err}`;
        console.error(err);
    } finally {
        textFile.value = "";
    }
});

textEncoding.addEventListener("change", refreshOpenedTextFile);

function repairGbMojibake(text) {
    const normalized = text.normalize("NFC");

    const cp1252 = new Map([
        [0x20AC, 0x80], [0x201A, 0x82], [0x0192, 0x83], [0x201E, 0x84],
        [0x2026, 0x85], [0x2020, 0x86], [0x2021, 0x87], [0x02C6, 0x88],
        [0x2030, 0x89], [0x0160, 0x8A], [0x2039, 0x8B], [0x0152, 0x8C],
        [0x017D, 0x8E], [0x2018, 0x91], [0x2019, 0x92], [0x201C, 0x93],
        [0x201D, 0x94], [0x2022, 0x95], [0x2013, 0x96], [0x2014, 0x97],
        [0x02DC, 0x98], [0x2122, 0x99], [0x0161, 0x9A], [0x203A, 0x9B],
        [0x0153, 0x9C], [0x017E, 0x9E], [0x0178, 0x9F]
    ]);

    const bytes = Uint8Array.from([...normalized], ch => {
        const cp = ch.codePointAt(0);

        if (cp <= 0xff)
            return cp;

        const byte = cp1252.get(cp);
        if (byte !== undefined)
            return byte;

        throw new Error(
            `Cannot recover byte from U+${cp.toString(16).toUpperCase()}`
        );
    });

    return new TextDecoder("gb18030", {fatal: true}).decode(bytes);
}

const documentMimeTypes = {
    docx: "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    xlsx: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    pptx: "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    epub: "application/epub+zip",
    odt: "application/vnd.oasis.opendocument.text",
    ods: "application/vnd.oasis.opendocument.spreadsheet",
    odp: "application/vnd.oasis.opendocument.presentation",
    txt: "text/plain;charset=utf-8",
    md: "text/markdown;charset=utf-8"
};

function getOfficeFormat(fileName) {
    const dot = fileName.lastIndexOf(".");
    return dot >= 0 ? fileName.slice(dot + 1).toLowerCase() : "";
}

function convertedFileName(fileName, config) {
    const dot = fileName.lastIndexOf(".");
    const stem = dot > 0 ? fileName.slice(0, dot) : fileName;
    const extension = dot > 0 ? fileName.slice(dot) : "";

    // Convert only the stem using the active backend and applied dictionaries.
    // Do not apply punctuation conversion to filenames.
    const convertedStem = document.getElementById("convertFilename").checked
        ? cc.convert(stem, config, false)
        : stem;

    if (!convertedStem ||
        /[<>:"/\\|?*\x00-\x1f]/u.test(convertedStem) ||
        /[. ]$/u.test(convertedStem) ||
        /^(CON|PRN|AUX|NUL|COM[1-9¹²³]|LPT[1-9¹²³])(?:\..*)?$/iu.test(convertedStem)) {
        throw new Error("Converted filename is invalid for Windows.");
    }

    return `${convertedStem}_converted${extension}`;
}

function clearOutputDownload() {
    if (outputDownloadUrl) {
        URL.revokeObjectURL(outputDownloadUrl);
    }

    outputDownloadUrl = null;
    outputDownloadLink.removeAttribute("href");
    outputDownloadLink.removeAttribute("download");
    outputDownloadLink.textContent = "";
    outputDownloadLink.hidden = true;
}

function prepareOutputDownload() {
    clearOutputDownload();

    const text = getEditorText(editorRight);
    if (!text) {
        out.textContent = "Download: output is empty.";
        return;
    }

    const blob = new Blob([text], {
        type: "text/plain;charset=utf-8"
    });

    const fileName = "opencc_output.txt";
    outputDownloadUrl = URL.createObjectURL(blob);
    outputDownloadLink.href = outputDownloadUrl;
    outputDownloadLink.download = fileName;
    outputDownloadLink.textContent = fileName;
    outputDownloadLink.hidden = false;

    out.textContent = `Output ready for download: ${fileName}`;
}

function clearOfficeResult() {
    if (officeDownloadUrl) {
        URL.revokeObjectURL(officeDownloadUrl);
    }

    officeDownloadUrl = null;
    officeDownloadName = "";
    delete officeDownloadBtn.dataset.url;
    delete officeDownloadBtn.dataset.filename;
    officeResultText.textContent = "";
    officeResult.hidden = true;
}

async function convertOfficeFile(file) {
    if (officeBusy || dictionaryUI?.isBusy()) return;
    if (!cc) {
        out.textContent = "Engine is not loaded yet.";
        return;
    }

    clearOfficeResult();

    const format = getOfficeFormat(file.name);

    if (!Object.hasOwn(documentMimeTypes, format)) {
        out.textContent = `Unsupported document format: ${format || 'unknown'}`;
        return;
    }

    const config = configInput.value;
    const punctuation = document.getElementById('punctuation').checked;
    const keepFont = document.getElementById('keepFont').checked;
    const controls = [...document.querySelectorAll('#dictionaryPanel button, #dictionaryPanel select, #dictionaryPanel textarea'), configInput, officeFile, officeDownloadBtn, document.getElementById('punctuation'),
        document.getElementById('keepFont'), document.getElementById('convertFilename'), document.getElementById('btn')];
    const previousDisabled = controls.map(control => control.disabled);
    officeBusy = true;
    controls.forEach(control => {
        control.disabled = true;
    });
    officeDrop.classList.add('disabled');
    officeDrop.setAttribute('aria-disabled', 'true');
    officeDrop.setAttribute('aria-busy', 'true');
    try {
        out.textContent = `Converting ${file.name} (${config})… This synchronous operation may pause the interface.`;

        // Two frames give the busy state a rendering opportunity; conversion still blocks.
        await new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)));

        if (format !== 'txt' && format !== 'md' && file.size > 64 * 1024 * 1024) {
            throw new Error('File exceeds the 64 MiB browser limit');
        }
        const inputBytes = new Uint8Array(await file.arrayBuffer());
        const startTime = performance.now();

        let outputBytes;
        if (format === 'txt' || format === 'md') {
            let encoding = textEncoding.value;
            if (document.getElementById('autoDetectEncoding').checked && inputBytes.length) {
                const detected = detectCjkEncoding(inputBytes);
                if (!detected.detected) throw new Error('Could not detect text encoding. Select an encoding and disable auto-detection.');
                encoding = detected.encoding;
            }
            const text = decodeTextBytes(inputBytes, encoding, true);
            const converted = cc.convert(text, config, punctuation);
            outputBytes = new TextEncoder().encode(converted);
        } else {
            outputBytes = cc.convertOfficeBytes(inputBytes, format, config, punctuation, keepFont);
        }

        const conversionMs = performance.now() - startTime;
        const blob = new Blob([outputBytes], {
            type: documentMimeTypes[format]
        });

        // Validate before creating the download URL so invalid names leave no result.
        const outputName = convertedFileName(file.name, config);
        officeDownloadUrl = URL.createObjectURL(blob);
        officeDownloadName = outputName;
        officeDownloadBtn.dataset.url = officeDownloadUrl;
        officeDownloadBtn.dataset.filename = officeDownloadName;

        officeResultText.textContent = `Ready: ${officeDownloadName} `;
        officeResult.hidden = false;

        out.textContent =
            `Document conversion completed.\n` +
            `Config: ${config}\n` +
            `Backend: ${cc.getBackend() === "wasm" ? "WebAssembly GC" : "JavaScript"}\n` +
            `Dictionary: ${cc.getDictionaryStatus()}\n` +
            `Punctuation: ${punctuation ? "enabled" : "disabled"}\n` +
            `Keep font: ${keepFont ? "enabled" : "disabled"}\n` +
            `Input: ${file.name}\n` +
            `Output: ${officeDownloadName}\n` +
            `Conversion time: ${conversionMs.toFixed(2)} ms\n` +
            `Click Download converted file when ready.`;
    } catch (err) {
        out.textContent = `Document conversion failed: ${err instanceof Error ? err.message : err}`;
        console.error(err);
    } finally {
        officeFile.value = "";
        officeBusy = false;
        controls.forEach((control, index) => {
            control.disabled = previousDisabled[index];
        });
        officeDrop.classList.remove('disabled');
        officeDrop.setAttribute('aria-disabled', 'false');
        officeDrop.setAttribute('aria-busy', 'false');
    }
}

officeDownloadBtn.addEventListener("click", () => {
    if (!officeDownloadUrl || !officeDownloadName) {
        return;
    }

    const a = document.createElement("a");
    a.href = officeDownloadUrl;
    a.download = officeDownloadName;
    a.click();
});

officeDrop.addEventListener("click", () => officeFile.click());

officeDrop.addEventListener("keydown", event => {
    if (event.key === "Enter" || event.key === " ") {
        event.preventDefault();
        officeFile.click();
    }
});

officeDrop.addEventListener("dragover", event => {
    event.preventDefault();
    officeDrop.classList.add("dragover");
});

officeDrop.addEventListener("dragleave", () => {
    officeDrop.classList.remove("dragover");
});

officeDrop.addEventListener("drop", event => {
    event.preventDefault();
    officeDrop.classList.remove("dragover");

    const file = event.dataTransfer?.files?.[0];
    if (file) {
        void convertOfficeFile(file);
    }
});

officeFile.addEventListener("change", () => {
    const file = officeFile.files?.[0];
    if (file) {
        void convertOfficeFile(file);
    }
});

window.addEventListener("beforeunload", () => {
    clearOfficeResult();
    clearOutputDownload();
});

configInput.addEventListener("change", () => {
    if (!cc) {
        out.textContent = "Engine is not loaded yet.";
        return;
    }

    const config = configInput.value.trim();

    if (!cc.isValidConfig(config)) {
        out.textContent = `Invalid config: ${config}`;
        return;
    }

    updateConfigDescription();
    out.textContent = `Current config set to: ${configInput.value}`;
});

document.getElementById("pasteBtn").onclick = async () => {
    try {
        const text = await navigator.clipboard.readText();
        setInputEditorText(text);
        textEncoding.value = "utf-8";
        out.textContent = "Pasted clipboard text into input.";
    } catch (err) {
        out.textContent = "Paste failed. Browser may have blocked clipboard access.";
        console.error(err);
    }
};

document.getElementById("copyBtn").onclick = async () => {
    try {
        const text = getEditorText(editorRight);
        await navigator.clipboard.writeText(text);
        out.textContent = "Copied output to clipboard.";
    } catch (err) {
        out.textContent = "Copy failed. Browser may have blocked clipboard access.";
        console.error(err);
    }
};

document.getElementById("normalizeBtn").onclick = () => {
    if (!cc) {
        out.textContent = "Engine is not loaded yet.";
        return;
    }

    const text = getEditorText(editorLeft);

    if (!text) {
        out.textContent = "Normalize: input is empty.";
        return;
    }

    const normalized = cc.normalizeCompatExtended(text);

    setInputEditorText(normalized);
    editorLeft.focus();

    out.textContent = "Input normalized with extended Unicode compatibility normalization.";
};

document.getElementById("gbMojibakeBtn").onclick = () => {
    const text = getEditorText(editorLeft);

    try {
        const repaired = repairGbMojibake(text);

        if (repaired === text) {
            out.textContent = "GB Mojibake: nothing to repair.";
            return;
        }

        setInputEditorText(repaired);
        editorLeft.focus();

        out.textContent = "Input repaired from GB Mojibake.";
    } catch {
        out.textContent = "GB Mojibake: nothing to repair.";
    }
};

document.getElementById("clearInputBtn").onclick = () => {
    startInputSession("");
    clearOpenedTextFile();
    textEncoding.value = "utf-8";
    out.textContent = "Input cleared.";
};

document.getElementById("deTofuBtn").onclick = () => {
    if (!cc) {
        out.textContent = "Engine is not loaded yet.";
        return;
    }

    const text = getEditorText(editorRight);

    if (!text) {
        out.textContent = "DeTofu: output is empty.";
        return;
    }

    const detofued = cc.detofu(text);

    setEditorText(editorRight, detofued);
    clearOutputDownload();
    editorRight.focus();

    out.textContent = "Output processed with DeTofu.";
};

document.getElementById("clearOutputBtn").onclick = () => {
    setEditorText(editorRight, "");
    clearOutputDownload();
    out.textContent = "Output cleared.";
};

downloadOutputBtn.onclick = prepareOutputDownload;

document.getElementById("btn").onclick = () => {
    if (!cc) {
        out.textContent = "Engine is not loaded yet.";
        return;
    }

    const text = getEditorText(editorLeft);

    if (!text) {
        out.textContent = "Convert: input is empty.";
        return;
    }

    const punctuation =
        document.getElementById("punctuation").checked;

    // Measure only the OpenccJava conversion itself.
    // CodeMirror updates, character counting, and zhoCheck are excluded.
    const startTime = performance.now();
    const converted = cc.convert(text, configInput.value, punctuation);
    const conversionMs = performance.now() - startTime;

    const inputCharCount = editorLeft.state.field(codePointCount);
    const outputDoc = editorRight.state.toText(converted);
    const outputDocCount = countCodePoints(outputDoc);
    const outputCharCount = outputDocCount + converted.length - outputDoc.length;

    const check =
        cc.zhoCheck(converted);

    const language =
        check === 1 ? "Traditional Chinese" :
            check === 2 ? "Simplified Chinese" :
                "Other";

    const charsPerSecond =
        conversionMs > 0 ? inputCharCount / (conversionMs / 1000) : 0;

    out.textContent =
        `Config: ${configInput.value}\n` +
        `Backend: ${cc.getBackend() === "wasm" ? "WebAssembly GC" : "JavaScript"}\n` +
        `Dictionary: ${cc.getDictionaryStatus()}\n` +
        `Punctuation: ${punctuation ? "enabled" : "disabled"}\n` +
        `Characters processed: ${inputCharCount.toLocaleString()}\n` +
        `Output characters: ${outputCharCount.toLocaleString()}\n` +
        `Conversion time: ${conversionMs.toFixed(2)} ms\n` +
        `Throughput: ${inputCharCount >= 1000 && conversionMs >= 1 ? (charsPerSecond / 1_000_000).toFixed(2) + "M chars/sec" : "n/a (short sample)"}\n` +
        `Output language detected: ${language}`;

    // Let the browser paint the status first, then update CodeMirror.
    // This keeps the UI responsive when replacing very large documents.
    requestAnimationFrame(() => {
        setEditorText(editorRight, outputDoc, replacementCount.of(outputDocCount));
        clearOutputDownload();
    });
};

// Export UI operations for the local browser integration harness.
export {editorLeft, editorRight, setInputEditorText, getEditorText, setEditorText, repairGbMojibake, convertOfficeFile};
// Engine errors, including Java auxiliary-operation failures, remain visible.
window.addEventListener('error', event => {
    out.textContent = `Error: ${event.error || event.message}`;
});
window.addEventListener('unhandledrejection', event => {
    out.textContent = `Error: ${event.reason}`;
});
