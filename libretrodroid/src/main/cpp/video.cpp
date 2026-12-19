/*
 *     Copyright (C) 2019  Filippo Scognamiglio
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

#include <GLES2/gl2.h>
#include <EGL/egl.h>
#include <cstdlib>
#include <string>
#include <cmath>
#include <utility>
#include <sstream>

#include "log.h"

#include "video.h"
#include "renderers/es3/framebufferrenderer.h"
#include "renderers/es3/imagerendereres3.h"
#include "renderers/es2/imagerendereres2.h"

namespace libretrodroid {

static void printGLString(const char *name, GLenum s) {
    const char *v = (const char *) glGetString(s);
    LOGI("GL %s = %s\n", name, v);
}

static std::string sanitizeSingleLineError(const std::string& raw) {
    std::string cleaned;
    cleaned.reserve(raw.size());
    bool lastWasSpace = true;
    for (char c : raw) {
        if (c == '\r' || c == '\n' || c == '\t') {
            if (!lastWasSpace) {
                cleaned.push_back(' ');
                lastWasSpace = true;
            }
        } else if (c == ' ') {
            if (!lastWasSpace) {
                cleaned.push_back(' ');
                lastWasSpace = true;
            }
        } else if (static_cast<unsigned char>(c) >= 32) {
            cleaned.push_back(c);
            lastWasSpace = false;
        }
    }
    while (!cleaned.empty() && cleaned.back() == ' ') {
        cleaned.pop_back();
    }
    constexpr size_t kMaxErrorChars = 96;
    if (cleaned.size() > kMaxErrorChars) {
        cleaned = cleaned.substr(0, kMaxErrorChars - 1) + "...";
    }
    return cleaned;
}

GLuint loadShader(GLenum shaderType, const char* pSource, std::string& outError) {
    GLuint shader = glCreateShader(shaderType);
    if (shader) {
        glShaderSource(shader, 1, &pSource, nullptr);
        glCompileShader(shader);
        GLint compiled = 0;
        glGetShaderiv(shader, GL_COMPILE_STATUS, &compiled);
        if (!compiled) {
            GLint infoLen = 0;
            glGetShaderiv(shader, GL_INFO_LOG_LENGTH, &infoLen);
            if (infoLen > 0) {
                char* buf = (char*) malloc(infoLen);
                if (buf) {
                    glGetShaderInfoLog(shader, infoLen, nullptr, buf);
                    LOGE("Could not compile shader %d:\n%s\n",
                         shaderType, buf);
                    outError = sanitizeSingleLineError(buf);
                    free(buf);
                }
            }
            if (outError.empty()) {
                outError = (shaderType == GL_VERTEX_SHADER)
                    ? "Vertex shader compile error"
                    : "Fragment shader compile error";
            }
            glDeleteShader(shader);
            shader = 0;
        }
    } else {
        outError = "glCreateShader failed";
    }
    return shader;
}

GLuint createProgram(
    const char* pVertexSource,
    const char* pFragmentSource,
    std::string& outError
) {
    GLuint vertexShader = loadShader(GL_VERTEX_SHADER, pVertexSource, outError);
    if (!vertexShader) {
        return 0;
    }

    GLuint pixelShader = loadShader(GL_FRAGMENT_SHADER, pFragmentSource, outError);
    if (!pixelShader) {
        glDeleteShader(vertexShader);
        return 0;
    }

    GLuint program = glCreateProgram();
    if (program) {
        glAttachShader(program, vertexShader);
        glAttachShader(program, pixelShader);
        glLinkProgram(program);
        GLint linkStatus = GL_FALSE;
        glGetProgramiv(program, GL_LINK_STATUS, &linkStatus);
        if (linkStatus != GL_TRUE) {
            GLint bufLength = 0;
            glGetProgramiv(program, GL_INFO_LOG_LENGTH, &bufLength);
            if (bufLength > 0) {
                char* buf = (char*) malloc(bufLength);
                if (buf) {
                    glGetProgramInfoLog(program, bufLength, nullptr, buf);
                    LOGE("Could not link program:\n%s\n", buf);
                    outError = sanitizeSingleLineError(buf);
                    free(buf);
                }
            }
            if (outError.empty()) {
                outError = "GL program link error";
            }
            glDeleteProgram(program);
            program = 0;
        }
    } else {
        outError = "glCreateProgram failed";
    }
    glDeleteShader(vertexShader);
    glDeleteShader(pixelShader);
    return program;
}

void Video::releaseShaderChain(std::vector<ShaderChainEntry>& chain) {
    for (const auto& entry : chain) {
        if (entry.gProgram != 0) {
            glDeleteProgram(entry.gProgram);
        }
    }
    chain.clear();
}

bool Video::compileShaderChain(
    const ShaderManager::Chain& shaders,
    std::vector<ShaderChainEntry>& outChain,
    std::string& outError
) {
    std::vector<ShaderChainEntry> builtChain;
    builtChain.reserve(shaders.passes.size());
    outError.clear();

    for (const auto& item : shaders.passes) {
        auto shader = ShaderChainEntry {};
        shader.gProgram = createProgram(item.vertex.data(), item.fragment.data(), outError);
        if (!shader.gProgram) {
            LOGE("Could not create gl program for shader pass: %s", outError.c_str());
            releaseShaderChain(builtChain);
            return false;
        }

        shader.gvPositionHandle = glGetAttribLocation(shader.gProgram, "vPosition");
        shader.gvCoordinateHandle = glGetAttribLocation(shader.gProgram, "vCoordinate");
        shader.gTextureHandle = glGetUniformLocation(shader.gProgram, "texture");
        shader.gPreviousPassTextureHandle = glGetUniformLocation(shader.gProgram, "previousPass");
        shader.gTextureSizeHandle = glGetUniformLocation(shader.gProgram, "textureSize");
        shader.gScreenDensityHandle = glGetUniformLocation(shader.gProgram, "screenDensity");

        if (shader.gvPositionHandle == -1 || shader.gvCoordinateHandle == -1) {
            LOGE("Custom shader missing required vPosition/vCoordinate attributes.");
            outError = "Missing vPosition/vCoordinate";
            glDeleteProgram(shader.gProgram);
            releaseShaderChain(builtChain);
            return false;
        }

        builtChain.push_back(shader);
    }

    outChain = std::move(builtChain);
    return true;
}

Video::ShaderCompileReport Video::getShaderCompileReport() const {
    std::lock_guard<std::mutex> lock(shaderReportLock);
    return shaderCompileReport;
}

void Video::updateProgram() {
    if (loadedShaderType.has_value() && loadedShaderType.value() == requestedShaderConfig) {
        return;
    }

    loadedShaderType = requestedShaderConfig;

    auto shaders = ShaderManager::getShader(requestedShaderConfig);
    std::vector<ShaderChainEntry> newChain;
    std::string compileError;
    int reportStatus =
        (requestedShaderConfig.type == ShaderManager::Type::SHADER_DEFAULT)
            ? SHADER_COMPILE_STATUS_DEFAULT_RESTORED
            : SHADER_COMPILE_STATUS_APPLIED_SUCCESS;

    if (!compileShaderChain(shaders, newChain, compileError)) {
        LOGE("Shader compilation/linking failed (%s). Falling back automatically to SHADER_DEFAULT.",
             compileError.c_str());
        reportStatus = SHADER_COMPILE_STATUS_COMPILE_ERROR;
        ShaderManager::Config fallbackConfig { ShaderManager::Type::SHADER_DEFAULT, {} };
        shaders = ShaderManager::getShader(fallbackConfig);
        std::string fallbackError;
        if (!compileShaderChain(shaders, newChain, fallbackError)) {
            LOGE("Could not create fallback default gl program: %s", fallbackError.c_str());
            throw std::runtime_error("Cannot create gl program");
        }
    }

    releaseShaderChain(shadersChain);
    shadersChain = std::move(newChain);
    renderer->setShaders(shaders);

    {
        std::lock_guard<std::mutex> lock(shaderReportLock);
        shaderCompileReport.revision += 1;
        shaderCompileReport.status = reportStatus;
        shaderCompileReport.errorLog =
            (reportStatus == SHADER_COMPILE_STATUS_COMPILE_ERROR) ? compileError : "";
    }
}

void Video::renderFrame() {
    if (skipDuplicateFrames && !isDirty) return;
    isDirty = false;

    glDisable(GL_DEPTH_TEST);

    glBindFramebuffer(GL_FRAMEBUFFER, 0);
    glClearColor(0.0F, 0.0F, 0.0F, 1.0F);
    glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

    if (immersiveModeEnabled) {
        immersiveMode.renderBackground(
            videoLayout.getScreenWidth(),
            videoLayout.getScreenHeight(),
            videoLayout.getBackgroundVertices(),
            videoLayout.getRelativeForegroundBounds(),
            videoLayout.getFramebufferVertices().data(),
            renderer->getTexture()
        );
    }

    updateProgram();
    for (int i = 0; i < shadersChain.size(); ++i) {
        auto shader = shadersChain[i];
        auto passData = renderer->getPassData(i);
        auto isLastPass = i == shadersChain.size() - 1;

        glBindFramebuffer(GL_FRAMEBUFFER, passData.framebuffer.value_or(0));

        glViewport(
            0,
            0,
            passData.width.value_or(videoLayout.getScreenWidth()),
            passData.height.value_or(videoLayout.getScreenHeight())
        );

        glUseProgram(shader.gProgram);

        auto vertices = isLastPass ? videoLayout.getForegroundVertices() : videoLayout.getFramebufferVertices();
        if (shader.gvPositionHandle != -1) {
            glVertexAttribPointer(shader.gvPositionHandle, 2, GL_FLOAT, GL_FALSE, 0, vertices.data());
            glEnableVertexAttribArray(shader.gvPositionHandle);
        }

        auto coordinates = videoLayout.getTextureCoordinates();
        if (shader.gvCoordinateHandle != -1) {
            glVertexAttribPointer(shader.gvCoordinateHandle, 2, GL_FLOAT, GL_FALSE, 0, coordinates.data());
            glEnableVertexAttribArray(shader.gvCoordinateHandle);
        }

        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, renderer->getTexture());
        if (shader.gTextureHandle != -1) {
            glUniform1i(shader.gTextureHandle, 0);
        }

        if (shader.gPreviousPassTextureHandle != -1 && passData.texture.has_value()) {
            glActiveTexture(GL_TEXTURE0 + 1);
            glBindTexture(GL_TEXTURE_2D, passData.texture.value());
            glUniform1i(shader.gPreviousPassTextureHandle, 1);
        }

        if (shader.gTextureSizeHandle != -1) {
            glUniform2f(shader.gTextureSizeHandle, getTextureWidth(), getTextureHeight());
        }

        if (shader.gScreenDensityHandle != -1) {
            glUniform1f(shader.gScreenDensityHandle, getScreenDensity());
        }

        glDrawArrays(GL_TRIANGLES, 0, 6);

        if (shader.gvPositionHandle != -1) {
            glDisableVertexAttribArray(shader.gvPositionHandle);
        }
        if (shader.gvCoordinateHandle != -1) {
            glDisableVertexAttribArray(shader.gvCoordinateHandle);
        }

        if (shader.gPreviousPassTextureHandle != -1 && passData.texture.has_value()) {
            glActiveTexture(GL_TEXTURE0 + 1);
            glBindTexture(GL_TEXTURE_2D, 0);
        }
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, 0);

        glUseProgram(0);
    }
}

float Video::getScreenDensity() {
    return std::min(videoLayout.getScreenWidth() / getTextureWidth(), videoLayout.getScreenHeight() / getTextureHeight());
}

float Video::getTextureWidth() {
    return renderer->lastFrameSize.first;
}

float Video::getTextureHeight() {
    return renderer->lastFrameSize.second;
}

void Video::onNewFrame(const void *data, unsigned width, unsigned height, size_t pitch) {
    if (data != nullptr) {
        renderer->onNewFrame(data, width, height, pitch);
        isDirty = true;
    }
}

void Video::updateScreenSize(unsigned width, unsigned height) {
    videoLayout.updateScreenSize(width, height);
}

void Video::updateViewportSize(Rect viewportRect) {
    videoLayout.updateViewportSize(viewportRect);
}

void Video::updateViewportAlignment(unsigned int viewportAlignment) {
    videoLayout.updateViewportAlignment(viewportAlignment);
}

void Video::updateRendererSize(unsigned int width, unsigned int height) {
    LOGD("Updating renderer size: %d x %d", width, height);
    renderer->updateRenderedResolution(width, height);
}

void Video::updateRotation(float rotation) {
    videoLayout.updateRotation(rotation);
}

void Video::updateStretchToViewport(bool stretchToViewport) {
    videoLayout.updateStretchToViewport(stretchToViewport);
}

Video::Video(
    RenderingOptions renderingOptions,
    ShaderManager::Config shaderConfig,
    bool bottomLeftOrigin,
    float rotation,
    bool skipDuplicateFrames,
    bool immersiveModeEnabled,
    Rect viewportRect,
    ImmersiveMode::Config immersiveModeConfig,
    unsigned int viewportAlignment
) :
    requestedShaderConfig(std::move(shaderConfig)),
    skipDuplicateFrames(skipDuplicateFrames),
    immersiveModeEnabled(immersiveModeEnabled),
    immersiveMode(immersiveModeConfig),
    videoLayout(bottomLeftOrigin, rotation, viewportRect, viewportAlignment) {

    printGLString("Version", GL_VERSION);
    printGLString("Vendor", GL_VENDOR);
    printGLString("Renderer", GL_RENDERER);
    printGLString("Extensions", GL_EXTENSIONS);
    initializeGLESLogCallbackIfNeeded();

    LOGI("Initializing graphics");

    glViewport(0, 0, videoLayout.getScreenWidth(), videoLayout.getScreenHeight());

    glUseProgram(0);

    initializeRenderer(renderingOptions);
}

void Video::updateShaderType(ShaderManager::Config shaderConfig) {
    requestedShaderConfig = std::move(shaderConfig);
}

void Video::initializeRenderer(RenderingOptions renderingOptions) {
    auto shaders = ShaderManager::getShader(requestedShaderConfig);

    if (renderingOptions.hardwareAccelerated) {
        renderer = new FramebufferRenderer(
            renderingOptions.width,
            renderingOptions.height,
            renderingOptions.useDepth,
            renderingOptions.useStencil,
            std::move(shaders)
        );
    } else {
        if (renderingOptions.openglESVersion >= 3) {
            renderer = new ImageRendererES3();
        } else {
            renderer = new ImageRendererES2();
        }
    }

    renderer->setPixelFormat(renderingOptions.pixelFormat);
    updateProgram();
}

void Video::updateAspectRatio(float aspectRatio) {
    videoLayout.updateAspectRatio(aspectRatio);
}

} //namespace libretrodroid
