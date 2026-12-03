import { Filesystem, Directory, Encoding } from '@capacitor/filesystem';
import { Capacitor } from '@capacitor/core';
import { useStoryStore } from '../stores/StoryStores';

// Version du format de cache : a incrementer si la structure change un jour.
const CACHE_VERSION = 'v3';
const FICHIER_CACHE = 'index-histoires.json';

/**
 * Lit un fichier en passant par le serveur local de la WebView.
 *
 * Filesystem.readFile traverse le pont natif : mesure a 2 095 ms pour 9,7 Mo,
 * soit 4,6 Mo/s. Le meme fichier par fetch met 412 ms. readFile reste en
 * secours si le serveur local refuse le chemin.
 */
async function lireTexte(chemin) {
  try {
    const reponse = await fetch(Capacitor.convertFileSrc(chemin));
    if (!reponse.ok) throw new Error('HTTP ' + reponse.status);
    return await reponse.text();
  } catch (err) {
    const lu = await Filesystem.readFile({ path: chemin, encoding: Encoding.UTF8 });
    return lu.data;
  }
}

export async function storiesIndex() {
  const storyStore = useStoryStore();

  var jsonStories = [];
  var errors = [];
  var path = storyStore.storagePath;

  if (path === '/sdcard/Documents/packs/') {
    try {
      var mainDirContent = await Filesystem.readdir({
        path: '',
        directory: Directory.Documents,
      });
    } catch (err) {
      errors.push('Impossible de lire le dossier Documents');
    }
    var createPacksDir = true;
    for (let dirName of mainDirContent?.files || []) {
      if (dirName.name == 'packs') {
        createPacksDir = false;
      }
    }
    if (createPacksDir) {
      try {
        await Filesystem.mkdir({ path: 'packs/', directory: Directory.Documents });
      } catch (err) {
        errors.push('Impossible de creer le dossier packs');
      }
    }
  }

  var packsDirContent;
  try {
    packsDirContent = await Filesystem.readdir({ path: path });
  } catch (err) {
    errors.push('Impossible de lire le contenu du dossier ' + path);
  }

  if (!packsDirContent?.files.length) {
    errors.push('Aucune histoire enregistree dans le dossier ' + path);
  } else {
    const dossiers = packsDirContent.files
      .filter((f) => f.type == 'directory')
      .map((f) => f.name)
      .sort();
    const signature = CACHE_VERSION + '|' + path + '|' + dossiers.join('|');

    let servieParCache = false;
    try {
      const uri = await Filesystem.getUri({
        path: FICHIER_CACHE,
        directory: Directory.Data,
      });
      const obj = JSON.parse(await lireTexte(uri.uri));
      if (obj.signature === signature && Array.isArray(obj.stories)) {
        jsonStories = obj.stories;
        servieParCache = true;
      }
    } catch (err) {
      jsonStories = [];
    }

    if (!servieParCache) {
      for (let nom of dossiers) {
        try {
          var texte = await lireTexte('file:///' + path + nom + '/story.json');
        } catch (err) {
          errors.push('Impossible de lire le story.json de "' + nom + '"');
          continue;
        }
        try {
          var jsonStory = JSON.parse(texte);
          jsonStory['name'] = nom;
          jsonStories.push(jsonStory);
        } catch (err) {
          errors.push('Le story.json de "' + nom + '" n est pas valide');
        }
      }
      try {
        await Filesystem.writeFile({
          path: FICHIER_CACHE,
          directory: Directory.Data,
          encoding: Encoding.UTF8,
          data: JSON.stringify({ signature: signature, stories: jsonStories }),
        });
      } catch (err) {
        // pas bloquant
      }
    }

    jsonStories = jsonStories.filter(
      (s) => !storyStore.unfavoriteStories?.includes(s.name)
    );
  }

  if (errors.length) {
    return { errors: true, data: errors };
  }
  return { errors: false, data: jsonStories };
}
