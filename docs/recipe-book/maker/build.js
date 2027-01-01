// Builds the recipe book (docs/recipe-book) from the mod's own recipes, texts, models and ponder schematics.
// Run it from the mod's root folder after a recipe, model or ponder changed: node docs/recipe-book/maker/build.js
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');
const { createHash } = require('crypto');

const MOD = 'create_trucksandstuff';
const HERE = 'docs/recipe-book/';
const IMAGES = HERE + 'images/';
const JAVA = 'src/main/java/net/forshen/createtrucksandstuff/ponder';
const RECIPES = `src/main/resources/data/${MOD}/recipe`;

// what stands for a tag in the pictures, and what it is called
const TAGS = {
  'c:plates/steel': [MOD + ':steel_sheet', 'Steel Sheet'],
  'c:plates/copper': ['create:copper_sheet', 'Copper Sheet'],
  'c:ingots/iron': ['minecraft:iron_ingot', 'Iron Ingot'],
  'c:ingots/steel': [MOD + ':steel_ingot', 'Steel Ingot'],
  'minecraft:coals': ['minecraft:coal', 'Coal or Charcoal'],
  'c:stripped_logs': ['minecraft:stripped_oak_log', 'Stripped Log (any wood)'],
  'c:stripped_woods': ['minecraft:stripped_oak_wood', 'Stripped Wood (any wood)'],
  'minecraft:planks': ['minecraft:oak_planks', 'Planks (any wood)'],
  'minecraft:wooden_slabs': ['minecraft:oak_slab', 'Wooden Slab (any wood)'],
};
const FLUIDS = { 'minecraft:water': ['texture:block/water_still', 'Water'], 'minecraft:lava': ['texture:block/lava_still', 'Lava'] };
const MACHINES = {
  'minecraft:crafting_shaped': ['minecraft:crafting_table', 'Crafting Table'],
  'minecraft:crafting_shapeless': ['minecraft:crafting_table', 'Crafting Table'],
  'create:mixing': ['create:mechanical_mixer', 'Mechanical Mixer'],
  'create:pressing': ['create:mechanical_press', 'Mechanical Press'],
  'create:compacting': ['create:mechanical_press', 'Mechanical Press on a Basin'],
  'create:item_application': [null, 'By hand, on the placed block'],
  [MOD + ':waterjet_cutting']: [MOD + ':waterjet', 'Waterjet'],
  [MOD + ':welding']: [MOD + ':welder', 'Welder'],
  [MOD + ':fitting']: [MOD + ':fitting_table', 'Fitting Table'],
};
const GROUPS = [
  ['Materials', 'steel_ingot steel_sheet steel_fluid_pipe steel_frame truck_casing steel_block steel_stairs steel_stairs_connected steel_slab steel_slab_connected steel_beam steel_beam_connected'],
  ['Machines', 'waterjet cutting_table welder welding_table fitting_table'],
  ['Road', 'dirt_wheel_ruts dirt_slab grass_slab gravel_slab soft_dirt soft_grass soft_dirt_slab soft_grass_slab soft_mud deep_mud soft_mud_slab deep_mud_slab soft_sand deep_sand soft_sand_slab deep_sand_slab'],
  ['Chassis', 'truck_frame truck_fender_full_block truck_fender_half_block truck_fender truck_fuel_tank truck_saddle truck_kingpin'],
  ['Load Floor', 'truck_flatbed steel_deck steel_deck_corner steel_deck_step steel_deck_raised_step cargo_pallet'],
  ['Cab', 'steel_panel smooth_steel_panel truck_cab_door steel_glass_pane steel_glass_edge_pane truck_steering_wheel'],
  ['Front and Exhaust', 'truck_grille truck_grille_block truck_bull_bar truck_exhaust_pipe truck_exhaust_elbow truck_exhaust_tip truck_exhaust_heat_shield shielded_truck_exhaust_elbow shielded_truck_exhaust_tip copper_truck_exhaust_pipe copper_truck_exhaust_elbow copper_truck_exhaust_tip copper_truck_exhaust_heat_shield copper_shielded_truck_exhaust_elbow copper_shielded_truck_exhaust_tip'],
  ['Depot', 'truck_depot'],
].map(([name, items]) => ({ name, items: items.split(' ') }));

const plainLook = id => id.replace(/industrial_|smooth_|_connected|_edge/g, '').replace(/(?:shielded_)?(truck_exhaust)_(pipe|elbow|heat_shield|tip)/, '$1');
const own = item => `${MOD}:${item}`;
const files = folder => fs.readdirSync(folder, { withFileTypes: true })
  .flatMap(entry => entry.isDirectory() ? files(path.join(folder, entry.name)) : [path.join(folder, entry.name)]);
const lang = JSON.parse(fs.readFileSync(`src/main/resources/assets/${MOD}/lang/en_us.json`, 'utf8'));

function ingredient(json) {
  // one of several, like an ingot or a sheet: the first one's picture, with every name
  if (Array.isArray(json)) {
    const parts = json.map(ingredient);

    return parts.every(part => part.label) ? { ...parts[0], label: parts.map(part => part.label).join(' or ') } : { ...parts[0], oneOf: parts };
  }

  if (typeof json === 'string') return json.startsWith('#') ? ingredient({ tag: json.slice(1) }) : { id: json, count: 1 };

  if (json.tag) {
    if (!TAGS[json.tag]) throw new Error(`Unknown tag: ${json.tag}. Add it to TAGS.`);

    return { id: TAGS[json.tag][0], label: TAGS[json.tag][1], count: 1 };
  }

  const fluid = json.fluid || (json.amount && json.id);

  if (fluid) {
    if (!FLUIDS[fluid]) throw new Error(`Unknown fluid: ${fluid}. Add it to FLUIDS.`);

    return { id: FLUIDS[fluid][0], label: FLUIDS[fluid][1], amount: json.amount };
  }

  return { id: json.item || json.id, count: 1 };
}

// Create itself lets a Mechanical Press make every full 2x2 or 3x3 of one ingredient in a Basin
function withPressing(recipe) {
  const parts = recipe.inputs[0].count;
  const isFullSquare = recipe.type === 'minecraft:crafting_shaped' && recipe.inputs.length === 1 && recipe.patternSize === parts
    && (parts === 4 || parts === 9);

  return isFullSquare ? [recipe, { ...recipe, file: recipe.file.replace('.json', '-pressed.json'), type: 'create:compacting', grid: null }] : [recipe];
}

const recipes = files(RECIPES).filter(file => file.endsWith('.json')).sort().map(file => {
  const json = JSON.parse(fs.readFileSync(file, 'utf8'));

  if (!MACHINES[json.type]) throw new Error(`Unknown recipe type: ${json.type} in ${file}. Add it to MACHINES.`);

  const recipe = { file: path.relative(RECIPES, file).replace(/\\/g, '/'), type: json.type, inputs: [], grid: null };
  const add = part => {
    const same = recipe.inputs.find(input => input.id === part.id && input.label === part.label && !part.amount);

    if (same) same.count++;
    else recipe.inputs.push({ ...part });
  };

  if (json.pattern) {
    recipe.patternSize = json.pattern.join('').length;
    recipe.grid = Array(9).fill(null);
    json.pattern.forEach((row, y) => [...row].forEach((key, x) => {
      if (key === ' ') return;

      recipe.grid[y * 3 + x] = ingredient(json.key[key]);
      add(recipe.grid[y * 3 + x]);
    }));
  } else {
    (json.ingredients || [json.ingredient]).map(ingredient).forEach(add);

    if (json.ingredient_count) recipe.inputs[0].count = json.ingredient_count;
  }

  if (json.type === 'minecraft:crafting_shapeless') {
    recipe.grid = Array(9).fill(null);
    json.ingredients.map(ingredient).forEach((part, slot) => { recipe.grid[slot] = part; });
  }

  recipe.outputs = [].concat(json.results || json.result).map(result => ({ id: result.id, count: result.count || 1 }));
  recipe.heated = json.heat_requirement === 'heated';
  // one item into its Industrial, connected, smooth or edge look and back
  recipe.isSwap = recipe.inputs.length === 1 && recipe.inputs[0].count === 1 && recipe.outputs[0].count === 1
    && plainLook(recipe.inputs[0].id) === plainLook(recipe.outputs[0].id);

  return recipe;
}).flatMap(withPressing);

// a beam that is cut off while making something else
const BEAMS = [own('steel_beam'), own('industrial_steel_beam')];
const isLeftOver = (recipe, output) => BEAMS.includes(output.id) && output !== recipe.outputs[0];
const mainOutputs = recipe => recipe.outputs.filter(output => !isLeftOver(recipe, output));
const mainIds = recipe => mainOutputs(recipe).map(output => output.id);

const STEEL = [own('steel_ingot'), own('steel_sheet')];

// the steel in one item, made the cheapest way; other materials do not count
function steelIn(item) {
  // an Industrial part is swapped from the light one, one for one
  const id = item.replace(':industrial_', ':');

  if (STEEL.includes(id)) return 1;

  const ways = recipes.filter(recipe => !recipe.isSwap && mainIds(recipe).includes(id));

  return ways.length ? Math.min(...ways.map(steelPerItem)) : 0;
}

function steelPerItem(recipe) {
  const steel = recipe.inputs.reduce((sum, input) => sum + (input.amount ? 0 : input.count * steelIn(input.id)), 0);

  const leftOver = recipe.outputs.filter(output => isLeftOver(recipe, output))
    .reduce((sum, output) => sum + output.count * steelIn(output.id), 0);

  return (steel - leftOver) / mainOutputs(recipe).reduce((sum, output) => sum + output.count, 0);
}

// what the Fitting Table also makes, for as much steel as another way or for more
recipes.forEach(recipe => {
  const others = recipes.filter(other => other.type !== recipe.type && !other.isSwap && mainIds(other).includes(recipe.outputs[0].id));

  recipe.isAlternative = recipe.type === MOD + ':fitting' && !recipe.isSwap && others.length > 0
    && steelPerItem(recipe) >= Math.min(...others.map(steelPerItem));
});

const shown = new Set(GROUPS.flatMap(group => group.items).flatMap(item => [own(item), own('industrial_' + item)]));
const missing = [...new Set(recipes.flatMap(recipe => recipe.outputs.map(output => output.id)))].filter(id => !shown.has(id));

if (missing.length) throw new Error(`Not in a group yet: ${missing.join(', ')}. Add them to GROUPS.`);

const ids = new Set(['create:blaze_burner', ...Object.values(MACHINES).map(machine => machine[0]).filter(Boolean)]);

recipes.forEach(recipe => [...recipe.inputs, ...recipe.outputs].forEach(part => ids.add(part.id)));

const scenes = readScenes();

execFileSync('java', [HERE + 'maker/RecipeIcons.java', IMAGES, ...ids, ...new Set(scenes.map(scene => scene.struct))], { stdio: 'inherit' });

const otherNames = Object.assign({}, ...JSON.parse(fs.readFileSync(IMAGES + 'names.json', 'utf8')));

fs.unlinkSync(IMAGES + 'names.json');

// only now every item has its name
recipes.flatMap(recipe => [...recipe.inputs, ...(recipe.grid || [])]).filter(part => part && part.oneOf)
  .forEach(part => { part.label = part.oneOf.map(one => one.label || nameOf(one.id)).join(' or '); });

// ---------------------------------------------------------------- ponders

// which scene opens from which items, read from the Java code that registers them
function readScenes() {
  const titles = {};

  for (const file of files(JAVA)) {
    const source = fs.readFileSync(file, 'utf8');
    const className = path.basename(file, '.java');

    for (const [, method, id] of source.matchAll(/static void (\w+)\(SceneBuilder[\s\S]*?scene\.title\("([^"]+)"/g)) titles[`${className}::${method}`] = id;
  }

  const found = new Map();
  const plugin = fs.readFileSync(JAVA + '/TrucksAndStuffPonders.java', 'utf8');

  for (const [, components, boards] of plugin.matchAll(/forComponents\(([\s\S]*?)\)\s*(\.addStoryBoard[\s\S]*?);/g)) {
    const items = [...components.matchAll(/\w+\.([A-Z][A-Z_]+)/g)].map(match => match[1].replace(/_ITEM$/, '').toLowerCase());

    for (const [, schematic, method] of boards.matchAll(/addStoryBoard\("([^"]+)",\s*(\w+::\w+)/g)) {
      const id = titles[method];

      if (!id) throw new Error(`No title found for ponder ${method}`);

      if (!found.has(id)) {
        const key = `${MOD}.ponder.${id}`;
        const steps = [];

        while (lang[`${key}.text_${steps.length + 1}`]) steps.push(lang[`${key}.text_${steps.length + 1}`]);

        found.set(id, { id, anchor: id.replace('/', '-'), title: lang[`${key}.header`], steps, items: [], struct: `art/ponder/${schematic.replace('/', '_')}.struct` });
      }

      items.forEach(item => found.get(id).items.push(item));
    }
  }

  return [...found.values()];
}

// ---------------------------------------------------------------- pages

const escape = text => String(text).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/"/g, '&quot;');
const slug = text => text.toLowerCase().replace(/[^a-z]+/g, '-');
const image = id => `images/${id.replace(/[:/]/g, '_')}.png`;

function nameOf(id) {
  const [namespace, name] = id.split(':');
  const names = namespace === MOD ? lang : otherNames;

  return names[`block.${namespace}.${name}`] || names[`item.${namespace}.${name}`] || name;
}

function summaryOf(item) {
  return (lang[`block.${MOD}.${item}.tooltip.summary`] || lang[`item.${MOD}.${item}.tooltip.summary`] || '').replace(/_/g, '');
}

const pageOf = {};

GROUPS.forEach(group => group.items.forEach(item => {
  pageOf[own(item)] = pageOf[own('industrial_' + item)] = `${slug(group.name)}.html#${item}`;
}));

function slot(part, extraClass = '') {
  if (!part) return '<span class="slot"></span>';

  const name = part.label || nameOf(part.id);
  const count = part.amount ? `<b>${part.amount} mB</b>` : part.count > 1 ? `<b>${part.count}</b>` : '';
  const content = `<img src="${image(part.id)}" alt="${escape(name)}">${count}`;
  const attributes = `class="slot ${extraClass}" data-name="${escape(name)}"`;

  return pageOf[part.id] ? `<a ${attributes} href="${pageOf[part.id]}">${content}</a>` : `<span ${attributes} tabindex="0">${content}</span>`;
}

// what a tick is kept under: a recipe that changes gets another key, so it has to be approved again
function approvalKey(recipe) {
  const craft = JSON.stringify([recipe.type, recipe.grid, recipe.inputs, recipe.outputs, recipe.heated]);

  return recipe.file.replace('.json', '') + '@' + createHash('sha1').update(craft).digest('hex').slice(0, 8);
}

const keysOf = recipes => recipes.map(approvalKey).join(' ');

// book.js shows and handles it
const approveBox = (recipe, name) =>
  `<label class="approve" hidden><input type="checkbox" data-approves="${approvalKey(recipe)}" aria-label="Approve ${escape(name)}"></label>`;

// a craft smaller than the grid stands in the middle of it; two wide or two high has no middle and stays at the top left
function centred(grid) {
  const used = [...grid.keys()].filter(slot => grid[slot]);
  const moveRight = Math.max(...used.map(slot => slot % 3)) === 0 ? 1 : 0;
  const moveDown = Math.max(...used) < 3 ? 1 : 0;
  const moved = Array(9).fill(null);

  used.forEach(slot => { moved[slot + moveDown * 3 + moveRight] = grid[slot]; });

  return moved;
}

function recipeBlock(recipe) {
  const [machineId, machineName] = MACHINES[recipe.type];
  const inputs = recipe.grid
    ? `<div class="grid">${centred(recipe.grid).map(part => slot(part)).join('')}</div>`
    : `<div class="row">${recipe.inputs.map(part => slot(part)).join('')}</div>`;
  const words = recipe.inputs.map(part => `${part.amount ? part.amount + ' mB' : part.count + '×'} ${escape(part.label || nameOf(part.id))}`).join(', ');
  const machineIcon = machineId ? `<img src="${image(machineId)}" alt="">` : '';
  const heat = recipe.heated ? `<span class="heat"><img src="${image('create:blaze_burner')}" alt="">Heated</span>` : '';

  return `<div class="recipe">
  <p class="machine">${machineIcon}${machineName}${heat}${approveBox(recipe, machineName)}</p>
  <div class="craft">${inputs}<span class="arrow" aria-hidden="true"></span><div class="row">${recipe.outputs.map(part => slot(part, 'result')).join('')}</div></div>
  <p class="words">${words}</p>
</div>`;
}

function swapRow(recipe) {
  const cell = (id, label) => `<td><span class="swap-item"><img src="${image(id)}" alt="">${pageOf[id] && !label ? `<a href="${pageOf[id]}">${escape(nameOf(id))}</a>` : escape(label || nameOf(id))}</span></td>`;

  return `<tr>${cell(recipe.inputs[0].id, recipe.inputs[0].label)}<td class="to">→</td>${cell(recipe.outputs[0].id)}<td class="where">${MACHINES[recipe.type][1]}</td></tr>`;
}

function alternatives(made) {
  const others = made.filter(recipe => recipe.isAlternative);

  if (!others.length) return '';

  const steel = amount => String(Math.round(amount * 100) / 100);
  const here = steelPerItem(others[0]);
  const usual = steelIn(others[0].outputs[0].id);
  const same = usual > 0 ? 'It costs the same steel here.' : 'It costs the same here.';
  const price = here > usual ? `One costs ${steel(here)} steel here, instead of ${steel(usual)}.` : same;

  return `<h3>Alternative</h3><p class="note">${price}</p><div class="recipes">${others.map(recipeBlock).join('')}</div>`;
}

const looksOf = item => [own(item), own('industrial_' + item)].filter(id => ids.has(id));
const recipesFor = item => recipes.filter(recipe => !recipe.isSwap && mainIds(recipe).some(id => looksOf(item).includes(id)));

const itemLinks = (title, ids) => ids.length
  ? `<h3>${title}</h3><ul class="links">${ids.map(id => `<li><a href="${pageOf[id]}"><img src="${image(id)}" alt="">${escape(nameOf(id))}</a></li>`).join('')}</ul>` : '';

function itemSection(item) {
  const looks = looksOf(item);
  const makes = recipe => recipe.outputs.some(output => looks.includes(output.id));
  const uses = recipe => recipe.inputs.some(input => looks.includes(input.id));
  const isIndustrial = recipe => recipe.outputs[0].id.includes(':industrial_') ? 1 : 0;
  const made = recipesFor(item).sort((a, b) => isIndustrial(a) - isIndustrial(b));
  const usual = made.filter(recipe => !recipe.isAlternative);
  const swaps = recipes.filter(recipe => makes(recipe) && recipe.isSwap).sort((a, b) => a.type.localeCompare(b.type));
  const usedIn = [...new Set(recipes.filter(recipe => uses(recipe) && !recipe.isSwap)
    .flatMap(recipe => recipe.outputs.map(output => output.id.replace(':industrial_', ':'))))].filter(id => !looks.includes(id));
  const cutFrom = [...new Set(recipes.filter(recipe => recipe.outputs.some(output => isLeftOver(recipe, output) && looks.includes(output.id)))
    .map(recipe => plainId(recipe.outputs[0].id)))];
  const ponders = scenes.filter(scene => scene.items.includes(item));
  const summary = summaryOf(item);

  return `<section class="item" id="${item}">
  <header>
    <div class="looks">${looks.map(id => `<figure><img src="${image(id)}" alt=""><figcaption>${id.includes(':industrial_') ? 'Industrial' : looks.length > 1 ? 'Regular' : ''}</figcaption></figure>`).join('')}</div>
    <div><h2>${escape(nameOf(own(item)))}</h2>${summary ? `<p class="summary">${escape(summary)}</p>` : ''}</div>
  </header>
  ${usual.length ? `<div class="recipes">${usual.map(recipeBlock).join('')}</div>` : swaps.length ? '' : '<p class="none">No recipe of its own.</p>'}
  ${alternatives(made)}
  ${swaps.length ? `<h3>Swap</h3><table class="swaps"><tbody>${swaps.map(swapRow).join('')}</tbody></table>` : ''}
  ${itemLinks('Left over when cutting', cutFrom)}
  ${itemLinks('Used in', usedIn)}
  ${ponders.length ? `<h3>Ponder</h3><ul class="links">${ponders.map(scene => `<li><a href="ponder.html#${scene.anchor}">${escape(scene.title)}</a></li>`).join('')}</ul>` : ''}
</section>`;
}

function sceneSection(scene) {
  const file = path.basename(scene.struct, '.struct');
  const items = [...new Set(scene.items)].filter(item => pageOf[own(item)]);

  return `<section class="item scene" id="${scene.anchor}">
  <h2>${escape(scene.title)}</h2>
  <img class="stage" src="images/${file}.png" alt="The scene of this ponder">
  <ol>${scene.steps.map(step => `<li>${escape(step)}</li>`).join('')}</ol>
  <h3>Opens from</h3>
  <ul class="links">${items.map(item => `<li><a href="${pageOf[own(item)]}"><img src="${image(own(item))}" alt="">${escape(nameOf(own(item)))}</a></li>`).join('')}</ul>
</section>`;
}

// ---------------------------------------------------------------- crafting tree

const plainId = id => id.replace(':industrial_', ':');
const treeItems = GROUPS.flatMap(group => group.items).map(own);

// a look without a recipe of its own (the connected casings) is made by swapping another item
function waysToMake(id) {
  const all = recipes.filter(recipe => mainIds(recipe).some(output => plainId(output) === id));
  const real = all.filter(recipe => !recipe.isSwap).sort((a, b) => a.isAlternative - b.isAlternative);

  return real.length ? real : all.filter(recipe => plainId(recipe.inputs[0].id) !== id);
}

const ownInputs = recipe => recipe.inputs.map(input => plainId(input.id)).filter(id => treeItems.includes(id));

// an item that needs itself somewhere down the line, as an ingredient or as the machine, can never be made
function checkLoops() {
  const safe = new Set();

  function visit(id, trail) {
    if (trail.includes(id)) throw new Error(`Recipe loop: ${[...trail.slice(trail.indexOf(id)), id].join(' needs ')}`);

    if (safe.has(id)) return;

    for (const recipe of waysToMake(id)) {
      const machine = MACHINES[recipe.type][0];
      const needed = treeItems.includes(machine) ? [...ownInputs(recipe), machine] : ownInputs(recipe);

      needed.forEach(next => visit(next, [...trail, id]));
    }

    safe.add(id);
  }

  treeItems.forEach(id => visit(id, []));
}

function treePage() {
  const mainRecipe = id => waysToMake(id).find(recipe => recipe.outputs.some(output => output.id === id));
  const depth = id => 1 + Math.max(0, ...(mainRecipe(id) ? ownInputs(mainRecipe(id)).map(depth) : []));
  const children = new Map();
  const roots = [];

  // every item is in the tree once, behind the ingredient that takes the most steps to make
  for (const id of treeItems) {
    const recipe = mainRecipe(id);

    if (!recipe) throw new Error(`No recipe for ${id}, so it has no place in the crafting tree.`);

    const parent = ownInputs(recipe).sort((a, b) => depth(b) - depth(a))[0] || recipe.inputs[0].id;

    if (!treeItems.includes(parent) && !roots.some(root => root.id === parent)) roots.push(recipe.inputs[0]);

    children.set(parent, [...(children.get(parent) || []), id]);
  }

  const size = id => 1 + (children.get(id) || []).reduce((sum, child) => sum + size(child), 0);
  const branch = id => children.has(id) ? `<ul>${children.get(id).map(child => `<li>${card(child)}${branch(child)}</li>`).join('')}</ul>` : '';

  function card(id) {
    const recipe = mainRecipe(id);
    const others = waysToMake(id).filter(way => way.outputs.some(output => output.id === id)).length - 1;
    const machine = MACHINES[recipe.type][1].replace(/,.*/, '') + (recipe.heated ? ', heated' : '');
    const count = recipe.outputs.find(output => output.id === id).count;

    return `<div class="node"><a class="made" href="${pageOf[id]}"><img src="${image(id)}" alt=""><span>${escape(nameOf(id))}${count > 1 ? ` ×${count}` : ''}<small>${machine}${others ? `, +${others} other way${others > 1 ? 's' : ''}` : ''}</small></span></a><div class="needs">${recipe.inputs.map(part => slot(part)).join('')}</div></div>`;
  }

  return `<p class="summary">Start on the left. Every item is shown once, behind its main ingredient, with everything one craft needs below its name. Industrial looks are swapped at the Fitting Table and are not shown.</p>
<div class="tree" tabindex="0" role="region" aria-label="Crafting tree"><ul>${roots.sort((a, b) => size(b.id) - size(a.id)).map(root => `<li><div class="node raw">${slot({ id: root.id, label: root.label })}</div>${branch(root.id)}</li>`).join('')}</ul></div>`;
}

function menu(currentPage) {
  const block = (name, page, links) => `<details${page === currentPage ? ' open' : ''}><summary>${name}</summary><ul>${links.map(([href, text, keys]) => `<li><a href="${href}"${keys ? ` data-recipes="${keys}"` : ''}>${escape(text)}</a></li>`).join('')}</ul></details>`;

  return `<a class="tree-link" href="tree.html"${currentPage === 'tree.html' ? ' aria-current="page"' : ''}>Crafting Tree</a>` + GROUPS.map(group => block(group.name, slug(group.name) + '.html', group.items.map(item => [pageOf[own(item)], nameOf(own(item)), keysOf(recipesFor(item))]))).join('')
    + block('Ponder', 'ponder.html', scenes.map(scene => ['ponder.html#' + scene.anchor, scene.title]));
}

function writePage(file, title, content, mainClass = '') {
  fs.writeFileSync(HERE + file, `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${title} - Trucks &amp; Stuff Recipe Book</title>
<link rel="stylesheet" href="book.css">
</head>
<body>
<nav>
  <a class="home" href="index.html">Trucks &amp; Stuff<small>Recipe Book</small></a>
  <input id="search" type="search" placeholder="Search for an item" aria-label="Search for an item">
  <div id="menu">${menu(file)}</div>
  <p id="nothing" hidden>Nothing found.</p>
</nav>
<main${mainClass ? ` class="${mainClass}"` : ''}>
<h1>${title}</h1>
${content}
</main>
<script src="book.js"></script>
</body>
</html>
`);
}

const tile = (href, picture, name) => `<li><a href="${href}"><img src="${picture}" alt="">${escape(name)}</a></li>`;

for (const group of GROUPS) writePage(slug(group.name) + '.html', group.name, group.items.map(itemSection).join('\n'));

checkLoops();
writePage('tree.html', 'Crafting Tree', treePage(), 'wide');
writePage('ponder.html', 'Ponder', scenes.map(sceneSection).join('\n'));
writePage('index.html', 'All Recipes', GROUPS.map(group => `<h2 class="group"><a href="${slug(group.name)}.html">${group.name}</a></h2>
<ul class="tiles">${group.items.map(item => tile(pageOf[own(item)], image(own(item)), nameOf(own(item)))).join('')}</ul>`).join('\n')
  + `<h2 class="group"><a href="ponder.html">Ponder</a></h2>
<ul class="tiles wide">${scenes.map(scene => tile('ponder.html#' + scene.anchor, `images/${path.basename(scene.struct, '.struct')}.png`, scene.title)).join('')}</ul>`);

console.log(`${recipes.length} recipes, ${Object.keys(pageOf).length / 2} items, ${scenes.length} ponders`);
