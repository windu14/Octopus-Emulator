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

#ifndef LIBRETRODROID_VIDEO_H
#define LIBRETRODROID_VIDEO_H

#include <GLES2/gl2.h>
#include <optional>
#include <array>
#include <cstdint>
#include <mutex>
#include <string>
#include <vector>

#include "renderers/renderer.h"
#include "shadermanager.h"
#include "utils/rect.h"
#include "immersivemode.h"
#include "videolayout.h"

namespace libretrodroid {

class Video {
public:

    struct RenderingOptions {
        bool hardwareAccelerated = false;
        unsigned int width;
        unsigned int height;
        bool useDepth;
        bool useStencil;
        int openglESVersion;
        int pixelFormat;
    };

    static constexpr int SHADER_COMPILE_STATUS_UNKNOWN = 0;
    static constexpr int SHADER_COMPILE_STATUS_APPLIED_SUCCESS = 1;
    static constexpr int SHADER_COMPILE_STATUS_DEFAULT_RESTORED = 2;
    static constexpr int SHADER_COMPILE_STATUS_COMPILE_ERROR = 3;

    struct ShaderCompileReport {
        int revision = 0;
        int status = SHADER_COMPILE_STATUS_UNKNOWN;
        std::string errorLog;
    };

    struct TypedUniform {
        GLint location = -1;
        GLenum type = 0;
    };

    struct ShaderChainEntry {
        GLuint gProgram = 0;
        GLint gvPositionHandle = -1;
        GLint gvCoordinateHandle = -1;
        GLint gvColorHandle = -1;
        std::vector<GLint> gTextureUniforms;
        std::vector<GLint> gPreviousPassTextureUniforms;
        GLint gScreenDensityHandle = -1;
        GLint gMvpMatrixHandle = -1;
        std::vector<TypedUniform> gInputSizeUniforms;
        std::vector<TypedUniform> gOutputSizeUniforms;
        TypedUniform gFrameCountUniform;
        TypedUniform gFrameDirectionUniform;
    };

    Video(
        RenderingOptions renderingOptions,
        ShaderManager::Config shaderConfig,
        bool bottomLeftOrigin,
        float rotation,
        bool skipDuplicateFrames,
        bool immersiveMode,
        Rect viewportRect,
        ImmersiveMode::Config immersiveModeConfig,
        unsigned int viewportAlignment
    );

    VideoLayout& getLayout() { return videoLayout; }

    void updateAspectRatio(float aspectRatio);
    void updateScreenSize(unsigned screenWidth, unsigned screenHeight);
    void updateViewportSize(Rect viewportRect);
    void updateViewportAlignment(unsigned int viewportAlignment);
    void updateRendererSize(unsigned width, unsigned height);
    void updateRotation(float rotation);
    void updateStretchToViewport(bool stretchToViewport);
    void updateShaderType(ShaderManager::Config shaderConfig);

    void renderFrame();

    void onNewFrame(const void *data, unsigned width, unsigned height, size_t pitch);

    uintptr_t getCurrentFramebuffer() {
        return renderer->getFramebuffer();
    };

    bool rendersInVideoCallback() {
        return renderer->rendersInVideoCallback();
    }

    ShaderCompileReport getShaderCompileReport() const;

private:
    void updateProgram();
    bool compileShaderChain(
        const ShaderManager::Chain& shaders,
        std::vector<ShaderChainEntry>& outChain,
        std::string& outError
    );
    void releaseShaderChain(std::vector<ShaderChainEntry>& chain);

    float getScreenDensity();
    float getTextureWidth();
    float getTextureHeight();

    void initializeRenderer(RenderingOptions renderingOptions);

private:
    ShaderManager::Config requestedShaderConfig = ShaderManager::Config {
        ShaderManager::Type::SHADER_DEFAULT
    };
    std::optional<ShaderManager::Config> loadedShaderType = std::nullopt;

    bool isDirty = false;
    bool skipDuplicateFrames = false;
    uint32_t frameCount = 0;

    std::vector<ShaderChainEntry> shadersChain;

    mutable std::mutex shaderReportLock;
    ShaderCompileReport shaderCompileReport;

    bool immersiveModeEnabled = false;
    ImmersiveMode immersiveMode;
    VideoLayout videoLayout;

    Renderer* renderer;
};

}

#endif //LIBRETRODROID_VIDEO_H
