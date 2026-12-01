from PIL import Image
import numpy as np
import os

icons_dir = 'C:/Users/eyeamfresh/Desktop/bluetooth_vehicle_command_center/pictures/icons'
output_js = 'C:/Users/eyeamfresh/Desktop/bluetooth_vehicle_command_center/preview/icon_library.js'

# Load all icon PNGs and convert to SVG path data
icon_data = {}

for fname in sorted(os.listdir(icons_dir)):
    if not fname.endswith('.png'):
        continue

    name = fname.replace('.png', '')
    img = Image.open(os.path.join(icons_dir, fname)).convert('L')
    arr = np.array(img)
    h, w = arr.shape

    # Threshold
    light = arr > 128

    # Find connected components using flood fill
    visited = np.zeros_like(light, dtype=bool)

    paths = []
    for y in range(h):
        for x in range(w):
            if light[y, x] and not visited[y, x]:
                # Found a new component - flood fill
                component_pixels = []
                stack = [(y, x)]
                while stack:
                    cy, cx = stack.pop()
                    if cy < 0 or cy >= h or cx < 0 or cx >= w:
                        continue
                    if visited[cy, cx] or not light[cy, cx]:
                        continue
                    visited[cy, cx] = True
                    component_pixels.append((cx, cy))
                    # Add neighbors (4-connected)
                    stack.append((cy + 1, cx))
                    stack.append((cy - 1, cx))
                    stack.append((cy, cx + 1))
                    stack.append((cy, cx - 1))

                if len(component_pixels) < 3:
                    continue

                # Create SVG path from component pixels
                # Sort pixels to create a reasonable path
                # Simple approach: create a path that goes through all pixels
                path_parts = ['M ' + str(component_pixels[0][0]) + ' ' + str(component_pixels[0][1])]
                for px, py in component_pixels[1:]:
                    path_parts.append('L ' + str(px) + ' ' + str(py))
                path_parts.append('Z')
                path_d = ' '.join(path_parts)
                paths.append(path_d)

    icon_data[name] = {
        'paths': paths,
        'size': [w, h],
        'viewBox': '0 0 ' + str(w) + ' ' + str(h)
    }

    print(name + ': ' + str(len(paths)) + ' paths, size ' + str(w) + 'x' + str(h))

# Write JavaScript file
with open(output_js, 'w') as f:
    f.write('// Auto-generated icon library from screenshot\n')
    f.write('const iconLibrary = {\n')
    for name, data in icon_data.items():
        # Escape backslashes and quotes in path data
        paths_js = []
        for p in data['paths']:
            p_escaped = p.replace("\\", "\\\\").replace("'", "\\'")
            paths_js.append("'" + p_escaped + "'")
        paths_str = ', '.join(paths_js)
        f.write("    '" + name + "': { label: '" + name + "', svg: '<path d=\\\"" + paths_str + "\\\" fill=\\\"currentColor\\\" />', viewBox: '" + data['viewBox'] + "' },\n")
    f.write('};\n')

print('\nWritten ' + str(len(icon_data)) + ' icons to ' + output_js)
