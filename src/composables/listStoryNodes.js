import { toRaw } from 'vue';
import { useStoryStore } from '../stores/StoryStores';
import { detectTypeOfStageNode } from './handleSlideClick';

// Version en une passe (index par uuid et par id) : la boucle imbriquée d'origine
// coûtait D x (A + N) itérations sur des objets réactifs, soit des dizaines de
// milliers par pack. Aucune journalisation ici : chaque console.log passe par le
// pont natif de Capacitor et sérialise l'objet entier.
export function useListStoryNodes() {
  const storyStore = useStoryStore();
  const sorted = new Map();
  for (const story of toRaw(storyStore.stories)) {
    const stages = new Map(story.stageNodes.map((s) => [s.uuid, s]));
    const actions = new Map(story.actionNodes.map((a) => [a.id, a]));
    for (const stageNode of story.stageNodes) {
      if (!stageNode.image) continue;
      const t = detectTypeOfStageNode(stageNode);
      if (t?.type !== 'displaySlideSet') continue;
      const action = actions.get(t.okTransition.actionNode);
      if (!action) continue;
      const i = t.okTransition.optionIndex;
      const next = stages.get(action.options[i < 0 ? 0 : i]);
      if (!next || detectTypeOfStageNode(next)?.type !== 'audioStory') continue;
      next.name = story.name;
      next.icon = stageNode.image;
      next.audioSlide = stageNode.audio;
      const l = sorted.get(next.name);
      l ? l.push(next) : sorted.set(next.name, [next]);
    }
  }
  storyStore.sortedStories = sorted;
}
