"""Blender 5.3, run from repository root with -- <folder of Rocketbox FBX and TGA files>."""
import bpy
from pathlib import Path
import sys
from mathutils import Vector
root=Path(sys.argv[-1]).resolve()
dest=Path('game3d/actors').resolve()
dest.mkdir(exist_ok=True)

def load(name, motion):
    bpy.ops.import_scene.fbx(filepath=str(root/(name+'.fbx')),use_anim=motion)
    return next(o for o in bpy.context.selected_objects if o.type=='ARMATURE')

for name,gender,output in [('Female_Adult_01','f','map'),('Male_Adult_05','m','scout'),('Military_Male_02','m','guard')]:
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene=bpy.context.scene
    rig=load(name,False)
    selected=list(bpy.context.selected_objects)
    for obj in selected:
        if obj.type!='MESH': continue
        for slot in obj.material_slots:
            mat=slot.material
            tex=next(root.glob(slot.name+'_color*.tga'))
            img=bpy.data.images.load(str(tex))
            img.scale(1024,1024)
            img.file_format='PNG'
            img.filepath_raw=str(root/(tex.stem+'.png'))
            img.save()
            img=bpy.data.images.load(img.filepath_raw)
            nodes=mat.node_tree.nodes
            nodes.clear()
            shader=nodes.new("ShaderNodeBsdfPrincipled")
            shader.inputs["Roughness"].default_value=.82
            color=nodes.new("ShaderNodeTexImage")
            color.image=img
            links=mat.node_tree.links
            links.new(shader.outputs[0],nodes.new("ShaderNodeOutputMaterial").inputs["Surface"])
            links.new(color.outputs["Color"],shader.inputs["Base Color"])
            if 'opacity' in slot.name:
                mat.surface_render_method='DITHERED'
                links.new(color.outputs["Alpha"],shader.inputs["Alpha"])
    rig.animation_data_create()
    rig.name='Hero'
    for clip,stem in [('Idle','idle_neutral_01'),('Walk','walk_neutral'),('Run','run_neutral')]:
        src=load(gender+'_'+stem+'.max',True)
        imported=list(bpy.context.selected_objects)
        end=int(src.animation_data.action.frame_range[1])
        rig.animation_data.action=None
        prior={}
        for frame in [*range(1,end,3 if clip=='Idle' else 1),end]:
            scene.frame_set(frame)
            mats={}
            for bone in rig.pose.bones:
                if bone.name not in src.pose.bones: continue
                world=src.matrix_world @ src.pose.bones[bone.name].matrix
                world.translation -= Vector((src.matrix_world.translation.x,src.matrix_world.translation.y,0))
                target=rig.matrix_world.inverted() @ world
                mats[bone.name]=target
                parent=bone.parent
                args={} if not parent else dict(parent_matrix=mats[parent.name],parent_matrix_local=parent.bone.matrix_local)
                basis=bone.bone.convert_local_to_pose(target,bone.bone.matrix_local,invert=True,**args)
                q=basis.to_quaternion()
                if bone.name in prior: q.make_compatible(prior[bone.name])
                prior[bone.name]=q
                bone.rotation_mode='QUATERNION'
                bone.rotation_quaternion=q
                bone.keyframe_insert('rotation_quaternion',frame=frame)
                if not parent:
                    bone.location=basis.translation
                    bone.keyframe_insert('location',frame=frame)
        act=rig.animation_data.action
        act.name=clip
        act.use_fake_user=True
        for obj in imported: bpy.data.objects.remove(obj,do_unlink=True)
        for a in list(bpy.data.actions):
            if a.name not in ('Idle','Walk','Run'): bpy.data.actions.remove(a)
    bpy.ops.object.select_all(action='DESELECT')
    for o in selected: o.select_set(True)
    bpy.context.view_layer.objects.active=rig
    scene.frame_set(1)
    bpy.ops.export_scene.gltf(filepath=str(dest/(output+'.glb')),use_selection=True,export_format='GLB',
        export_animation_mode='ACTIONS',export_frame_range=False,export_force_sampling=True,export_frame_step=2,
        export_image_format='AUTO',export_optimize_animation_size=True)
